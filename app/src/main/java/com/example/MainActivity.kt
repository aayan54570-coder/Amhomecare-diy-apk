package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.AiUiState
import com.example.ai.HomecareAiViewModel
import com.example.ai.configureAppCheck
import com.example.auth.AuthScreen
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.data.model.WorkspaceRole
import com.example.data.repository.HomecareRepository
import com.example.i18n.AppLanguage
import com.example.i18n.LanguagePreferenceStore
import com.example.i18n.LocalStrings
import com.example.i18n.ProvideAppLanguage
import com.example.ui.admin.AdminScreen
import com.example.ui.components.AmHomecareWorkspaceHeader
import com.example.ui.customer.CustomerScreen
import com.example.ui.technician.TechnicianScreen
import com.example.ui.theme.AmHomecareTheme
import com.example.ui.viewmodel.HomecareViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    configureAppCheck(this, intent)
    enableEdgeToEdge()
    setContent { AmHomecareRoot() }
  }
}

@Composable
fun AmHomecareRoot(auth: FirebaseAuth? = null) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val resolvedAuth = remember(auth) { auth ?: Firebase.auth }
  val languageStore = remember(context) { LanguagePreferenceStore(context.applicationContext) }
  val languageFlow = remember(languageStore) { languageStore.languageFlow }
  val selectedLanguage by
    languageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.EN)

  val authStateFlow = remember(resolvedAuth) { resolvedAuth.authStateFlow() }
  val currentUser by
    authStateFlow.collectAsStateWithLifecycle(
      initialValue = remember(resolvedAuth) { resolvedAuth.currentUser }
    )

  AmHomecareTheme {
    ProvideAppLanguage(language = selectedLanguage) {
      val user = currentUser
      if (user == null) {
        AuthScreen(
          onSelectLanguage = { lang -> scope.launch { languageStore.setLanguage(lang) } },
          onAuthSuccess = {},
        )
      } else {
        key(user.uid) {
          HomecareAuthenticatedApp(
            currentUserId = user.uid,
            userEmail = user.email ?: "",
            userDisplayName = user.displayName ?: "",
            languageStore = languageStore,
            onSignedOut = {},
          )
        }
      }
    }
  }
}

@Composable
private fun HomecareAuthenticatedApp(
  currentUserId: String,
  userEmail: String,
  userDisplayName: String,
  languageStore: LanguagePreferenceStore,
  onSignedOut: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  val strings = LocalStrings.current
  val snackbarHostState = remember { SnackbarHostState() }

  val vm: HomecareViewModel =
    viewModel(
      key = currentUserId,
      factory =
        viewModelFactory {
          initializer {
            val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
            val databaseId = app.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(databaseId)
            HomecareViewModel(
              repository = HomecareRepository(db),
              languageStore = languageStore,
              currentUserId = currentUserId,
              userEmail = userEmail,
              userDisplayName = userDisplayName,
            )
          }
        },
    )

  val activeWorkspace by vm.activeWorkspace.collectAsStateWithLifecycle()
  val isBusy by vm.isBusy.collectAsStateWithLifecycle()
  val feedback by vm.feedbackMessage.collectAsStateWithLifecycle()
  val customerBookings by vm.customerBookings.collectAsStateWithLifecycle()
  val technicianBookings by vm.technicianBookings.collectAsStateWithLifecycle()
  val ownTechProfile by vm.ownTechnicianProfile.collectAsStateWithLifecycle()
  val adminBookings by vm.adminBookings.collectAsStateWithLifecycle()
  val adminTechnicians by vm.adminTechnicians.collectAsStateWithLifecycle()

  val aiVm: HomecareAiViewModel = viewModel()
  val customerAiState: AiUiState by aiVm.customerAiState.collectAsStateWithLifecycle()
  val techAiState: AiUiState by aiVm.techAiState.collectAsStateWithLifecycle()

  LaunchedEffect(feedback) {
    val msg = feedback
    if (!msg.isNullOrBlank()) {
      snackbarHostState.showSnackbar(msg)
      vm.clearFeedback()
    }
  }

  Scaffold(
    contentWindowInsets = WindowInsets.safeDrawing,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
  ) { innerPadding ->
    Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
      AmHomecareWorkspaceHeader(
        activeWorkspace = activeWorkspace,
        onSelectWorkspace = vm::switchWorkspace,
        onSelectLanguage = vm::selectLanguage,
        onSignOut = { signOut(credentialManager, scope, onSignOutComplete = onSignedOut) },
      )

      Box(modifier = Modifier.weight(1f)) {
        Crossfade(targetState = activeWorkspace, label = "workspaceCrossfade") { role ->
          when (role) {
            WorkspaceRole.CUSTOMER -> {
              CustomerScreen(
                bookingsState = customerBookings,
                defaultUserName = userDisplayName,
                isBusy = isBusy,
                aiState = customerAiState,
                onDiagnoseWithAi = aiVm::diagnoseCustomerIssue,
                onResetAi = aiVm::resetCustomerAi,
                onCreateBooking = { name, phone, address, service, notes, date, slot, method, price, onDone ->
                  vm.createBooking(
                    customerName = name,
                    customerPhone = phone,
                    address = address,
                    serviceType = service,
                    issueNotes = notes,
                    scheduledDate = date,
                    scheduledSlot = slot,
                    paymentMethod = method,
                    estimatedPriceInr = price,
                    successMessage = strings.bookingConfirmedMsg,
                    onDone = onDone,
                  )
                },
                onPayBooking = { bookingId, method ->
                  vm.payForBooking(bookingId, method, strings.paymentCompleteMsg)
                },
                onCancelBooking = { bookingId ->
                  vm.cancelBooking(bookingId, strings.bookingCancelledMsg)
                },
              )
            }
            WorkspaceRole.TECHNICIAN -> {
              TechnicianScreen(
                ownProfileState = ownTechProfile,
                jobsState = technicianBookings,
                defaultName = userDisplayName,
                isBusy = isBusy,
                techAiState = techAiState,
                onRequestAiGuide = aiVm::generateTechnicianChecklist,
                onResetAiGuide = aiVm::resetTechAi,
                onSaveProfile = vm::saveOwnTechnicianProfile,
                onSetAvailability = vm::setOwnTechnicianAvailability,
                onUpdateJob = vm::updateBookingByTechnician,
              )
            }
            WorkspaceRole.ADMIN -> {
              AdminScreen(
                isAuthorizedAdmin = vm.isAuthorizedAdmin,
                bookingsState = adminBookings,
                techniciansState = adminTechnicians,
                isBusy = isBusy,
                onAssignTechnician = vm::adminAssignTechnician,
                onUpdateBookingStatus = vm::adminUpdateBookingStatus,
                onCreateTechnician = vm::adminCreateTechnician,
                onSeedStarterTeam = { vm.adminSeedStarterTeam(strings.adminTeamSeededMsg) },
                onUpdateTechnician = vm::adminUpdateTechnician,
              )
            }
          }
        }
      }
    }
  }
}
