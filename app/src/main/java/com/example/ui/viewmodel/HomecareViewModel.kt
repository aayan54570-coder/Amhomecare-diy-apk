package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Booking
import com.example.data.model.BookingStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.ServiceType
import com.example.data.model.TechAvailability
import com.example.data.model.TechSpecialty
import com.example.data.model.Technician
import com.example.data.model.UserProfile
import com.example.data.model.WorkspaceRole
import com.example.data.repository.HomecareRepository
import com.example.i18n.AppLanguage
import com.example.i18n.LanguagePreferenceStore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

class HomecareViewModel(
  private val repository: HomecareRepository,
  private val languageStore: LanguagePreferenceStore,
  val currentUserId: String,
  val userEmail: String,
  val userDisplayName: String,
) : ViewModel() {

  val isAuthorizedAdmin: Boolean = repository.isAdminEmail(userEmail)

  private val _activeWorkspace = MutableStateFlow(WorkspaceRole.CUSTOMER)
  val activeWorkspace: StateFlow<WorkspaceRole> = _activeWorkspace.asStateFlow()

  private val _isBusy = MutableStateFlow(false)
  val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

  private val _feedbackMessage = MutableStateFlow<String?>(null)
  val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

  val userProfile: StateFlow<UiState<UserProfile?>> =
    repository
      .observeUserProfile(currentUserId)
      .toUiState("Observe user profile")

  val customerBookings: StateFlow<UiState<List<Booking>>> =
    repository
      .observeCustomerBookings(currentUserId)
      .toUiState("Observe customer bookings")

  val technicianBookings: StateFlow<UiState<List<Booking>>> =
    repository
      .observeTechnicianBookings(currentUserId)
      .toUiState("Observe technician bookings")

  val ownTechnicianProfile: StateFlow<UiState<Technician?>> =
    repository
      .observeOwnTechnicianProfile(currentUserId)
      .toUiState("Observe own technician profile")

  val adminBookings: StateFlow<UiState<List<Booking>>> =
    if (isAuthorizedAdmin) {
        repository.observeAllBookingsForAdmin(currentUserId)
      } else {
        flowOf(emptyList())
      }
      .toUiState("Observe all admin bookings")

  val adminTechnicians: StateFlow<UiState<List<Technician>>> =
    if (isAuthorizedAdmin) {
        repository.observeAllTechniciansForAdmin(currentUserId)
      } else {
        flowOf(emptyList())
      }
      .toUiState("Observe all admin technicians")

  init {
    viewModelScope.launch {
      val savedLang = languageStore.languageFlow.first()
      repository.ensureUserProfile(
        uid = currentUserId,
        displayName = userDisplayName,
        email = userEmail,
        initialLanguage = savedLang,
      )
    }
    viewModelScope.launch {
      userProfile.collect { state ->
        if (state is UiState.Success && state.data != null) {
          val profile = state.data
          val cloudLang = AppLanguage.fromCode(profile.preferredLanguage)
          if (languageStore.languageFlow.first() != cloudLang) {
            languageStore.setLanguage(cloudLang)
          }
          _activeWorkspace.value = WorkspaceRole.safeFrom(profile.activeWorkspace)
        }
      }
    }
  }

  fun selectLanguage(language: AppLanguage) {
    viewModelScope.launch {
      languageStore.setLanguage(language)
      repository.updateLanguagePreference(currentUserId, language)
    }
  }

  fun switchWorkspace(role: WorkspaceRole) {
    _activeWorkspace.value = role
    viewModelScope.launch { repository.updateActiveWorkspace(currentUserId, role) }
  }

  fun clearFeedback() {
    _feedbackMessage.value = null
  }

  fun createBooking(
    customerName: String,
    customerPhone: String,
    address: String,
    serviceType: ServiceType,
    issueNotes: String,
    scheduledDate: String,
    scheduledSlot: String,
    paymentMethod: PaymentMethod,
    estimatedPriceInr: Int = serviceType.defaultPriceInr,
    successMessage: String,
    onDone: () -> Unit,
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      val res =
        repository.createBooking(
          customerName = customerName,
          customerPhone = customerPhone,
          address = address,
          serviceType = serviceType,
          issueNotes = issueNotes,
          scheduledDate = scheduledDate,
          scheduledSlot = scheduledSlot,
          paymentMethod = paymentMethod,
          estimatedPriceInr = estimatedPriceInr,
        )
      _isBusy.value = false
      res
        .onSuccess {
          _feedbackMessage.value = successMessage
          onDone()
        }
        .onFailure { err -> _feedbackMessage.value = err.localizedMessage ?: "Booking failed" }
    }
  }

  fun payForBooking(bookingId: String, method: PaymentMethod, successMessage: String) {
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.payForBooking(bookingId, method)
      _isBusy.value = false
      res
        .onSuccess { _feedbackMessage.value = successMessage }
        .onFailure { err -> _feedbackMessage.value = err.localizedMessage ?: "Payment failed" }
    }
  }

  fun cancelBooking(bookingId: String, successMessage: String) {
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.cancelBooking(bookingId)
      _isBusy.value = false
      res
        .onSuccess { _feedbackMessage.value = successMessage }
        .onFailure { err -> _feedbackMessage.value = err.localizedMessage ?: "Cancellation failed" }
    }
  }

  fun saveOwnTechnicianProfile(
    existingTechId: String?,
    name: String,
    phone: String,
    specialty: TechSpecialty,
    availability: TechAvailability,
    onDone: () -> Unit,
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      val res =
        repository.upsertOwnTechnicianProfile(
          existingTechId = existingTechId,
          name = name,
          phone = phone,
          specialty = specialty,
          availability = availability,
        )
      _isBusy.value = false
      res
        .onSuccess { onDone() }
        .onFailure { err -> _feedbackMessage.value = err.localizedMessage ?: "Save failed" }
    }
  }

  fun setOwnTechnicianAvailability(techId: String, availability: TechAvailability) {
    viewModelScope.launch {
      repository.updateOwnTechnicianAvailability(techId, availability).onFailure { err ->
        _feedbackMessage.value = err.localizedMessage ?: "Status update failed"
      }
    }
  }

  fun updateBookingByTechnician(
    bookingId: String,
    nextStatus: BookingStatus,
    notes: String?,
    markPaid: Boolean,
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.updateBookingByTechnician(bookingId, nextStatus, notes, markPaid)
      _isBusy.value = false
      res.onFailure { err -> _feedbackMessage.value = err.localizedMessage ?: "Update failed" }
    }
  }

  fun adminCreateTechnician(
    ownerUid: String,
    name: String,
    phone: String,
    specialty: TechSpecialty,
    onDone: () -> Unit,
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.adminCreateTechnician(ownerUid, name, phone, specialty)
      _isBusy.value = false
      res
        .onSuccess { onDone() }
        .onFailure { err -> _feedbackMessage.value = err.localizedMessage ?: "Add technician failed" }
    }
  }

  fun adminSeedStarterTeam(successMessage: String) {
    viewModelScope.launch {
      _isBusy.value = true
      val starter =
        listOf(
          Triple("Rajesh Kumar", "9845011223", TechSpecialty.AC_REPAIR),
          Triple("Vikram Gowda", "9845044556", TechSpecialty.FRIDGE_REPAIR),
          Triple("Suresh Nair", "9845077889", TechSpecialty.ALL),
        )
      var failed: Throwable? = null
      for ((name, phone, spec) in starter) {
        val r = repository.adminCreateTechnician(currentUserId, name, phone, spec)
        if (r.isFailure) failed = r.exceptionOrNull()
      }
      _isBusy.value = false
      if (failed == null) {
        _feedbackMessage.value = successMessage
      } else {
        _feedbackMessage.value = failed.localizedMessage ?: "Starter team setup failed"
      }
    }
  }

  fun adminUpdateTechnician(techId: String, availability: TechAvailability, active: Boolean) {
    viewModelScope.launch {
      repository.adminUpdateTechnician(techId, availability, active).onFailure { err ->
        _feedbackMessage.value = err.localizedMessage ?: "Technician update failed"
      }
    }
  }

  fun adminAssignTechnician(bookingId: String, technician: Technician, onDone: () -> Unit) {
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.adminAssignTechnician(bookingId, technician)
      _isBusy.value = false
      res
        .onSuccess { onDone() }
        .onFailure { err -> _feedbackMessage.value = err.localizedMessage ?: "Assign failed" }
    }
  }

  fun adminUpdateBookingStatus(
    bookingId: String,
    status: BookingStatus,
    paymentStatus: PaymentStatus,
  ) {
    viewModelScope.launch {
      repository.adminUpdateBookingStatus(bookingId, status, paymentStatus).onFailure { err ->
        _feedbackMessage.value = err.localizedMessage ?: "Status update failed"
      }
    }
  }

  private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
    this.map<T, UiState<T>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "$label failed", rootError)
        emit(UiState.Error(rootError.message ?: "Unable to sync data"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  private companion object {
    const val TAG = "HomecareVM"
    const val STOP_TIMEOUT_MILLIS = 5000L
  }
}
