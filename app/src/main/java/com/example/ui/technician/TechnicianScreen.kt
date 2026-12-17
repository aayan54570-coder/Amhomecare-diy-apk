package com.example.ui.technician

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.AiUiState
import com.example.ai.TechnicianAiGuideSheetContent
import com.example.data.model.Booking
import com.example.data.model.BookingStatus
import com.example.data.model.PaymentStatus
import com.example.data.model.ServiceType
import com.example.data.model.TechAvailability
import com.example.data.model.TechSpecialty
import com.example.data.model.Technician
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.components.BookingStatusBadge
import com.example.ui.components.PaymentStatusBadge
import com.example.ui.components.localizedAvailability
import com.example.ui.components.localizedServiceTitle
import com.example.ui.components.localizedSpecialty
import com.example.ui.components.servicePinFromId
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldSoft
import com.example.ui.theme.OnChampagneGold
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenContainer
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TechnicianScreen(
  ownProfileState: UiState<Technician?>,
  jobsState: UiState<List<Booking>>,
  defaultName: String,
  isBusy: Boolean,
  techAiState: AiUiState,
  onRequestAiGuide: (serviceType: ServiceType, issueNotes: String, language: AppLanguage) -> Unit,
  onResetAiGuide: () -> Unit,
  onSaveProfile: (
    existingTechId: String?,
    name: String,
    phone: String,
    specialty: TechSpecialty,
    availability: TechAvailability,
    onDone: () -> Unit,
  ) -> Unit,
  onSetAvailability: (techId: String, availability: TechAvailability) -> Unit,
  onUpdateJob: (bookingId: String, nextStatus: BookingStatus, notes: String?, markPaid: Boolean) -> Unit,
) {
  val strings = LocalStrings.current
  val currentLanguage = LocalAppLanguage.current
  var showProfileDialog by remember { mutableStateOf(false) }
  var queueTab by remember { mutableIntStateOf(0) }
  var aiGuideBooking by remember { mutableStateOf<Booking?>(null) }

  val ownTech = (ownProfileState as? UiState.Success)?.data
  val allJobs = (jobsState as? UiState.Success)?.data ?: emptyList()
  val activeJobs =
    allJobs.filter {
      it.statusEnum() != BookingStatus.COMPLETED && it.statusEnum() != BookingStatus.CANCELLED
    }
  val completedJobs = allJobs.filter { it.statusEnum() == BookingStatus.COMPLETED }
  val collectedEarnings =
    completedJobs
      .filter { it.paymentStatusEnum() == PaymentStatus.PAID }
      .sumOf { it.estimatedPriceInr }

  LazyColumn(
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
    modifier = Modifier.fillMaxSize(),
  ) {
    item {
      Text(
        text = strings.techConsoleTitle,
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onBackground,
      )
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        TechStatCard(
          label = strings.techMetricActive,
          value = activeJobs.size.toString(),
          modifier = Modifier.weight(1f),
        )
        TechStatCard(
          label = strings.techMetricCompleted,
          value = completedJobs.size.toString(),
          modifier = Modifier.weight(1f),
        )
        TechStatCard(
          label = strings.techMetricCollected,
          value = "₹$collectedEarnings",
          modifier = Modifier.weight(1.2f),
        )
      }
    }

    item {
      TechnicianStatusCard(
        technician = ownTech,
        onEditProfile = { showProfileDialog = true },
        onSetAvailability = { avail ->
          if (ownTech != null) onSetAvailability(ownTech.id, avail)
        },
      )
    }

    item { WhiteGloveProtocolCard() }

    item {
      Column {
        Text(
          text = strings.techAssignedJobs,
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(8.dp))
        TabRow(
          selectedTabIndex = queueTab,
          containerColor = MaterialTheme.colorScheme.surface,
          contentColor = MaterialTheme.colorScheme.primary,
        ) {
          Tab(
            selected = queueTab == 0,
            onClick = { queueTab = 0 },
            text = { Text("${strings.techQueueActive} (${activeJobs.size})") },
          )
          Tab(
            selected = queueTab == 1,
            onClick = { queueTab = 1 },
            text = { Text("${strings.techQueueHistory} (${completedJobs.size})") },
          )
        }
      }
    }

    when (jobsState) {
      is UiState.Loading -> {
        item {
          Box(
            modifier = Modifier.fillMaxWidth().padding(32.dp),
            contentAlignment = Alignment.Center,
          ) {
            CircularProgressIndicator()
          }
        }
      }
      is UiState.Error -> {
        item {
          Text(
            text = jobsState.message,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium,
          )
        }
      }
      is UiState.Success -> {
        val visibleJobs = if (queueTab == 0) activeJobs else completedJobs
        if (visibleJobs.isEmpty()) {
          item {
            Surface(
              shape = RoundedCornerShape(20.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Build,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(44.dp),
                )
                Text(strings.techNoJobsTitle, style = MaterialTheme.typography.titleMedium)
                Text(
                  text = strings.techNoJobsHint,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        } else {
          items(visibleJobs, key = { it.id }) { booking ->
            TechnicianJobCard(
              booking = booking,
              isBusy = isBusy,
              onRequestAiGuide = {
                aiGuideBooking = booking
                onRequestAiGuide(booking.serviceEnum(), booking.issueNotes, currentLanguage)
              },
              onAdvanceStatus = { nextStatus, notes, markPaid ->
                onUpdateJob(booking.id, nextStatus, notes, markPaid)
              },
            )
          }
        }
      }
    }
  }

  if (showProfileDialog) {
    TechnicianProfileDialog(
      existing = ownTech,
      defaultName = defaultName,
      isBusy = isBusy,
      onSave = { name, phone, specialty, avail ->
        onSaveProfile(ownTech?.id, name, phone, specialty, avail) { showProfileDialog = false }
      },
      onDismiss = { showProfileDialog = false },
    )
  }

  aiGuideBooking?.let { booking ->
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = {
        aiGuideBooking = null
        onResetAiGuide()
      },
      sheetState = sheetState,
      containerColor = MaterialTheme.colorScheme.surface,
    ) {
      TechnicianAiGuideSheetContent(
        serviceType = booking.serviceEnum(),
        issueNotes = booking.issueNotes,
        aiState = techAiState,
        onDismiss = {
          aiGuideBooking = null
          onResetAiGuide()
        },
      )
    }
  }
}

@Composable
private fun WhiteGloveProtocolCard() {
  val strings = LocalStrings.current
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = ChampagneGoldSoft.copy(alpha = 0.65f),
    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.45f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Rounded.WorkspacePremium,
          contentDescription = null,
          tint = OnChampagneGold,
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
          text = strings.techChecklistTitle,
          style = MaterialTheme.typography.titleSmall,
          color = OnChampagneGold,
          fontWeight = FontWeight.Bold,
        )
      }
      strings.techChecklistItems.forEach { step ->
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(14.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text(
            text = step,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    }
  }
}

@Composable
private fun TechStatCard(label: String, value: String, modifier: Modifier = Modifier) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.35f)),
    shadowElevation = 2.dp,
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun TechnicianStatusCard(
  technician: Technician?,
  onEditProfile: () -> Unit,
  onSetAvailability: (TechAvailability) -> Unit,
) {
  val strings = LocalStrings.current

  Surface(
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    shadowElevation = 2.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = technician?.name ?: strings.techProfileSetupTitle,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text =
              if (technician != null) {
                "${localizedSpecialty(technician.specialtyEnum(), strings)} • ★ ${technician.rating}"
              } else {
                strings.techNoJobsHint
              },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        OutlinedButton(
          onClick = onEditProfile,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.testTag("tech_edit_profile_button"),
        ) {
          Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text(
            if (technician == null) strings.saveProfile else strings.techEditProfile,
            style = MaterialTheme.typography.labelMedium,
          )
        }
      }

      if (technician != null) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text(
          text = strings.techAvailabilityLabel,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          TechAvailability.entries.forEach { avail ->
            val selected = technician.availabilityEnum() == avail
            FilterChip(
              selected = selected,
              onClick = { onSetAvailability(avail) },
              label = { Text(localizedAvailability(avail, strings)) },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor =
                    if (avail == TechAvailability.AVAILABLE) SuccessGreenContainer
                    else MaterialTheme.colorScheme.primaryContainer,
                  selectedLabelColor =
                    if (avail == TechAvailability.AVAILABLE) SuccessGreen
                    else MaterialTheme.colorScheme.primary,
                ),
              modifier = Modifier.testTag("tech_avail_${avail.name.lowercase()}"),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun TechnicianJobCard(
  booking: Booking,
  isBusy: Boolean,
  onRequestAiGuide: () -> Unit,
  onAdvanceStatus: (BookingStatus, String?, Boolean) -> Unit,
) {
  val strings = LocalStrings.current
  val status = booking.statusEnum()
  val paymentStatus = booking.paymentStatusEnum()
  var notes by remember(booking.id, booking.technicianNotes) {
    mutableStateOf(booking.technicianNotes ?: "")
  }
  var collectPayment by remember(booking.id, booking.paymentStatus) {
    mutableStateOf(paymentStatus == PaymentStatus.PAID)
  }

  Surface(
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    shadowElevation = 2.dp,
    modifier =
      Modifier.fillMaxWidth()
        .animateContentSize(spring())
        .testTag("tech_job_card_${booking.id}"),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      val isRoyalVip = booking.issueNotes.contains("[Royal White-Glove]")
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = localizedServiceTitle(booking.serviceEnum(), strings),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            if (isRoyalVip) {
              Spacer(Modifier.width(6.dp))
              Surface(
                color = ChampagneGoldSoft,
                shape = RoundedCornerShape(50),
                border = BorderStroke(0.75.dp, ChampagneGold),
              ) {
                Icon(
                  Icons.Rounded.WorkspacePremium,
                  contentDescription = null,
                  tint = OnChampagneGold,
                  modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp).size(12.dp),
                )
              }
            }
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              Icons.Rounded.Pin,
              null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
              text = "${strings.servicePinLabel}: ${servicePinFromId(booking.id)}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
        BookingStatusBadge(status = status)
      }

      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          Icons.Rounded.Person,
          null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(booking.customerName, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.width(14.dp))
        Icon(
          Icons.Rounded.Phone,
          null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(booking.customerPhone, style = MaterialTheme.typography.bodyMedium)
      }

      Row(verticalAlignment = Alignment.Top) {
        Icon(
          Icons.Rounded.LocationOn,
          null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
          text = "${booking.address} • ${booking.scheduledDate} (${booking.scheduledSlot})",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      if (booking.issueNotes.isNotBlank()) {
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = booking.issueNotes,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(10.dp),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "₹${booking.estimatedPriceInr}",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.Bold,
        )
        PaymentStatusBadge(paymentStatus = paymentStatus)
      }

      if (status != BookingStatus.COMPLETED && status != BookingStatus.CANCELLED) {
        Text(
          text = strings.techQuickNotesLabel,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          strings.techQuickNotePresets.forEach { preset ->
            AssistChip(
              onClick = {
                notes = if (notes.isBlank()) preset else "$notes • $preset"
              },
              label = { Text(preset, style = MaterialTheme.typography.labelSmall) },
            )
          }
        }

        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text(strings.techNotesLabel) },
          maxLines = 2,
          modifier = Modifier.fillMaxWidth(),
        )

        if (paymentStatus == PaymentStatus.PENDING) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = collectPayment, onCheckedChange = { collectPayment = it })
            Text(strings.markPaymentCollected, style = MaterialTheme.typography.bodySmall)
          }
        }

        val (nextStatus, actionLabel, actionIcon) =
          when (status) {
            BookingStatus.ASSIGNED, BookingStatus.REQUESTED ->
              Triple(BookingStatus.EN_ROUTE, strings.techActionEnRoute, Icons.Rounded.DirectionsCar)
            BookingStatus.EN_ROUTE ->
              Triple(BookingStatus.IN_PROGRESS, strings.techActionStartWork, Icons.Rounded.PlayArrow)
            else ->
              Triple(BookingStatus.COMPLETED, strings.techActionComplete, Icons.Rounded.CheckCircle)
          }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = onRequestAiGuide,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.height(48.dp).testTag("tech_ai_guide_${booking.id}"),
          ) {
            Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(strings.aiTechAssistantAction, style = MaterialTheme.typography.labelMedium)
          }

          Button(
            onClick = { onAdvanceStatus(nextStatus, notes.ifBlank { null }, collectPayment) },
            enabled = !isBusy,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f).height(48.dp).testTag("tech_advance_${booking.id}"),
          ) {
            Icon(actionIcon, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(actionLabel, style = MaterialTheme.typography.labelLarge)
          }
        }
      }
    }
  }
}

@Composable
private fun TechnicianProfileDialog(
  existing: Technician?,
  defaultName: String,
  isBusy: Boolean,
  onSave: (String, String, TechSpecialty, TechAvailability) -> Unit,
  onDismiss: () -> Unit,
) {
  val strings = LocalStrings.current
  var name by remember { mutableStateOf(existing?.name ?: defaultName) }
  var phone by remember { mutableStateOf(existing?.phone ?: "") }
  var specialty by remember { mutableStateOf(existing?.specialtyEnum() ?: TechSpecialty.ALL) }
  val availability = existing?.availabilityEnum() ?: TechAvailability.AVAILABLE

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(strings.techProfileSetupTitle) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text(strings.techNameLabel) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = phone,
          onValueChange = { phone = it },
          label = { Text(strings.phoneLabel) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Text(strings.techSpecialtyLabel, style = MaterialTheme.typography.labelMedium)
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          TechSpecialty.entries.forEach { spec ->
            FilterChip(
              selected = specialty == spec,
              onClick = { specialty = spec },
              label = { Text(localizedSpecialty(spec, strings)) },
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (name.trim().length >= 2 && phone.trim().length >= 5) {
            onSave(name, phone, specialty, availability)
          }
        },
        enabled = !isBusy,
      ) {
        Text(strings.saveProfile)
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text(strings.closeLabel) } },
  )
}
