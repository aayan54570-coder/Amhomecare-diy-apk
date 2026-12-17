package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AssignmentInd
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Booking
import com.example.data.model.BookingStatus
import com.example.data.model.PaymentStatus
import com.example.data.model.ServiceType
import com.example.data.model.TechAvailability
import com.example.data.model.TechSpecialty
import com.example.data.model.Technician
import com.example.i18n.LocalStrings
import com.example.ui.components.BookingStatusBadge
import com.example.ui.components.PaymentStatusBadge
import com.example.ui.components.localizedAvailability
import com.example.ui.components.localizedBookingStatus
import com.example.ui.components.localizedServiceTitle
import com.example.ui.components.localizedSpecialty
import com.example.ui.theme.AzureSecondary
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldSoft
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.OnChampagneGold
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenContainer
import com.example.ui.viewmodel.UiState

@Composable
fun AdminScreen(
  isAuthorizedAdmin: Boolean,
  bookingsState: UiState<List<Booking>>,
  techniciansState: UiState<List<Technician>>,
  isBusy: Boolean,
  onAssignTechnician: (bookingId: String, technician: Technician, onDone: () -> Unit) -> Unit,
  onUpdateBookingStatus: (bookingId: String, status: BookingStatus, paymentStatus: PaymentStatus) -> Unit,
  onCreateTechnician: (ownerUid: String, name: String, phone: String, specialty: TechSpecialty, onDone: () -> Unit) -> Unit,
  onSeedStarterTeam: () -> Unit,
  onUpdateTechnician: (techId: String, availability: TechAvailability, active: Boolean) -> Unit,
) {
  val strings = LocalStrings.current

  if (!isAuthorizedAdmin) {
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.AdminPanelSettings,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(48.dp),
          )
          Text(
            text = strings.adminAccessRestrictedTitle,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = strings.adminAccessRestrictedHint,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
    return
  }

  val bookings = (bookingsState as? UiState.Success)?.data ?: emptyList()
  val technicians = (techniciansState as? UiState.Success)?.data ?: emptyList()

  var selectedTab by remember { mutableIntStateOf(0) }
  var statusFilter by remember { mutableStateOf<BookingStatus?>(null) }
  var searchQuery by remember { mutableStateOf("") }
  var assignTargetBooking by remember { mutableStateOf<Booking?>(null) }
  var showAddTechDialog by remember { mutableStateOf(false) }

  val activeJobsCount =
    bookings.count {
      it.statusEnum() != BookingStatus.COMPLETED && it.statusEnum() != BookingStatus.CANCELLED
    }
  val paidRevenue =
    bookings
      .filter { it.paymentStatusEnum() == PaymentStatus.PAID }
      .sumOf { it.estimatedPriceInr }

  Column(modifier = Modifier.fillMaxSize()) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
      Text(
        text = strings.adminTitle,
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onBackground,
      )
      Spacer(Modifier.height(8.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AdminKpiCard(
          icon = Icons.Rounded.EventNote,
          label = strings.adminKpiTotalBookings,
          value = bookings.size.toString(),
          modifier = Modifier.weight(1f),
        )
        AdminKpiCard(
          icon = Icons.Rounded.Build,
          label = strings.adminKpiActiveJobs,
          value = activeJobsCount.toString(),
          modifier = Modifier.weight(1f),
        )
      }
      Spacer(Modifier.height(8.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AdminKpiCard(
          icon = Icons.Rounded.CurrencyRupee,
          label = strings.adminKpiRevenue,
          value = "₹$paidRevenue",
          modifier = Modifier.weight(1f),
        )
        AdminKpiCard(
          icon = Icons.Rounded.Groups,
          label = strings.adminKpiTechnicians,
          value = technicians.size.toString(),
          modifier = Modifier.weight(1f),
        )
      }
    }

    TabRow(
      selectedTabIndex = selectedTab,
      containerColor = MaterialTheme.colorScheme.surface,
      contentColor = MaterialTheme.colorScheme.primary,
    ) {
      Tab(
        selected = selectedTab == 0,
        onClick = { selectedTab = 0 },
        text = { Text("${strings.adminTabBookings} (${bookings.size})") },
        modifier = Modifier.testTag("admin_tab_bookings"),
      )
      Tab(
        selected = selectedTab == 1,
        onClick = { selectedTab = 1 },
        text = { Text("${strings.adminTabTechnicians} (${technicians.size})") },
        modifier = Modifier.testTag("admin_tab_technicians"),
      )
    }

    if (selectedTab == 0) {
      val filteredBookings =
        bookings.filter { b ->
          val matchesStatus = statusFilter == null || b.statusEnum() == statusFilter
          val q = searchQuery.trim().lowercase()
          val matchesQuery =
            q.isEmpty() ||
              b.customerName.lowercase().contains(q) ||
              b.customerPhone.lowercase().contains(q) ||
              b.address.lowercase().contains(q)
          matchesStatus && matchesQuery
        }

      LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
      ) {
        if (bookings.isNotEmpty()) {
          item { ServiceMixAnalyticsCard(bookings = bookings) }
        }

        item {
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(strings.adminSearchBookingsHint) },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            trailingIcon = {
              if (searchQuery.isNotEmpty()) {
                IconButton(onClick = { searchQuery = "" }) {
                  Icon(Icons.Rounded.Close, strings.closeLabel)
                }
              }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("admin_search_input"),
          )
        }

        item {
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            FilterChip(
              selected = statusFilter == null,
              onClick = { statusFilter = null },
              label = { Text(strings.adminFilterAll) },
            )
            BookingStatus.entries.forEach { st ->
              FilterChip(
                selected = statusFilter == st,
                onClick = { statusFilter = st },
                label = { Text(localizedBookingStatus(st, strings)) },
                colors =
                  FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                  ),
              )
            }
          }
        }

        if (bookingsState is UiState.Loading) {
          item {
            Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
              CircularProgressIndicator()
            }
          }
        } else {
          items(filteredBookings, key = { it.id }) { booking ->
            AdminBookingCard(
              booking = booking,
              onAssignClick = { assignTargetBooking = booking },
              onMarkCompleted = {
                onUpdateBookingStatus(booking.id, BookingStatus.COMPLETED, PaymentStatus.PAID)
              },
              onTogglePaid = {
                val nextPay =
                  if (booking.paymentStatusEnum() == PaymentStatus.PAID) PaymentStatus.PENDING
                  else PaymentStatus.PAID
                onUpdateBookingStatus(booking.id, booking.statusEnum(), nextPay)
              },
            )
          }
        }
      }
    } else {
      LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
      ) {
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Button(
              onClick = { showAddTechDialog = true },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.weight(1f).height(48.dp).testTag("admin_add_tech_button"),
            ) {
              Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(strings.adminAddTechnician, style = MaterialTheme.typography.labelMedium)
            }
            if (technicians.isEmpty()) {
              OutlinedButton(
                onClick = onSeedStarterTeam,
                enabled = !isBusy,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("admin_seed_team_button"),
              ) {
                Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.adminSeedTeamAction, style = MaterialTheme.typography.labelMedium)
              }
            }
          }
        }

        if (technicians.isEmpty()) {
          item {
            Surface(
              shape = RoundedCornerShape(18.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = strings.adminNoTechnicians,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(20.dp),
              )
            }
          }
        } else {
          items(technicians, key = { it.id }) { tech ->
            AdminTechnicianCard(
              technician = tech,
              onToggleActive = { isActive ->
                onUpdateTechnician(tech.id, tech.availabilityEnum(), isActive)
              },
              onCycleAvailability = { nextAvail ->
                onUpdateTechnician(tech.id, nextAvail, tech.active)
              },
            )
          }
        }
      }
    }
  }

  assignTargetBooking?.let { booking ->
    AssignTechnicianDialog(
      booking = booking,
      technicians = technicians.filter { it.active },
      isBusy = isBusy,
      onAssign = { tech ->
        onAssignTechnician(booking.id, tech) { assignTargetBooking = null }
      },
      onDismiss = { assignTargetBooking = null },
    )
  }

  if (showAddTechDialog) {
    AddTechnicianDialog(
      isBusy = isBusy,
      onAdd = { uid, name, phone, spec ->
        onCreateTechnician(uid, name, phone, spec) { showAddTechDialog = false }
      },
      onDismiss = { showAddTechDialog = false },
    )
  }
}

@Composable
private fun ServiceMixAnalyticsCard(bookings: List<Booking>) {
  val strings = LocalStrings.current
  val total = bookings.size.coerceAtLeast(1).toFloat()
  val segments =
    listOf(
      Triple(ServiceType.AC_REPAIR, CobaltPrimary, bookings.count { it.serviceEnum() == ServiceType.AC_REPAIR }),
      Triple(ServiceType.AC_INSTALLATION, AzureSecondary, bookings.count { it.serviceEnum() == ServiceType.AC_INSTALLATION }),
      Triple(ServiceType.FRIDGE_REPAIR, CyanAccent, bookings.count { it.serviceEnum() == ServiceType.FRIDGE_REPAIR }),
      Triple(ServiceType.WASHING_MACHINE_REPAIR, SuccessGreen, bookings.count { it.serviceEnum() == ServiceType.WASHING_MACHINE_REPAIR }),
    )

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Text(
        text = strings.adminServiceMixTitle,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
      )
      Canvas(modifier = Modifier.fillMaxWidth().height(12.dp)) {
        var currentX = 0f
        segments.forEach { (_, color, count) ->
          if (count > 0) {
            val segWidth = (count / total) * size.width
            drawRoundRect(
              color = color,
              topLeft = Offset(currentX, 0f),
              size = Size(segWidth.coerceAtLeast(6f), size.height),
              cornerRadius = CornerRadius(8f, 8f),
            )
            currentX += segWidth
          }
        }
      }
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        segments.forEach { (type, color, count) ->
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(color))
            Spacer(Modifier.width(5.dp))
            Text(
              text = "${localizedServiceTitle(type, strings)} ($count)",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun AdminKpiCard(
  icon: ImageVector,
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.35f)),
    shadowElevation = 2.dp,
    modifier = modifier,
  ) {
    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
      Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(10.dp)) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.padding(8.dp).size(18.dp),
        )
      }
      Spacer(Modifier.width(10.dp))
      Column {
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
}

@Composable
private fun AdminBookingCard(
  booking: Booking,
  onAssignClick: () -> Unit,
  onMarkCompleted: () -> Unit,
  onTogglePaid: () -> Unit,
) {
  val strings = LocalStrings.current
  val status = booking.statusEnum()
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth().testTag("admin_booking_${booking.id}"),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      val isRoyalVip = booking.issueNotes.contains("[Royal White-Glove]")
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = "${localizedServiceTitle(booking.serviceEnum(), strings)} • ₹${booking.estimatedPriceInr}",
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
          Text(
            text = "${booking.customerName} • ${booking.customerPhone}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        BookingStatusBadge(status = status)
      }

      Text(
        text = "${booking.address} (${booking.scheduledDate}, ${booking.scheduledSlot})",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text =
            if (!booking.technicianName.isNullOrBlank()) {
              "${strings.assignedTechnicianLabel}: ${booking.technicianName}"
            } else {
              strings.waitingTechnicianLabel
            },
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Box(modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onTogglePaid)) {
          PaymentStatusBadge(paymentStatus = booking.paymentStatusEnum())
        }
      }

      if (status != BookingStatus.COMPLETED && status != BookingStatus.CANCELLED) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = onAssignClick,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.weight(1f).testTag("admin_assign_btn_${booking.id}"),
          ) {
            Icon(Icons.Rounded.AssignmentInd, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(strings.adminAssignTech, style = MaterialTheme.typography.labelMedium)
          }
          Button(
            onClick = onMarkCompleted,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.weight(1f),
          ) {
            Text(strings.statusCompleted, style = MaterialTheme.typography.labelMedium)
          }
        }
      }
    }
  }
}

@Composable
private fun AdminTechnicianCard(
  technician: Technician,
  onToggleActive: (Boolean) -> Unit,
  onCycleAvailability: (TechAvailability) -> Unit,
) {
  val strings = LocalStrings.current
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = technician.name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text =
              "${localizedSpecialty(technician.specialtyEnum(), strings)} • ${technician.phone}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(checked = technician.active, onCheckedChange = onToggleActive)
      }

      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        TechAvailability.entries.forEach { avail ->
          FilterChip(
            selected = technician.availabilityEnum() == avail,
            onClick = { onCycleAvailability(avail) },
            label = { Text(localizedAvailability(avail, strings)) },
          )
        }
      }
    }
  }
}

@Composable
private fun AssignTechnicianDialog(
  booking: Booking,
  technicians: List<Technician>,
  isBusy: Boolean,
  onAssign: (Technician) -> Unit,
  onDismiss: () -> Unit,
) {
  val strings = LocalStrings.current
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(strings.adminSelectTechnician) },
    text = {
      if (technicians.isEmpty()) {
        Text(strings.adminNoTechnicians, style = MaterialTheme.typography.bodyMedium)
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          technicians.forEach { tech ->
            val isMatch =
              tech.specialtyEnum() == TechSpecialty.ALL ||
                tech.specialtyEnum().name == booking.serviceEnum().name
            Surface(
              shape = RoundedCornerShape(12.dp),
              color =
                if (isMatch) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                else MaterialTheme.colorScheme.surfaceVariant,
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .clickable(enabled = !isBusy) { onAssign(tech) },
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    tech.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text =
                      "${localizedSpecialty(tech.specialtyEnum(), strings)} • ★ ${tech.rating} • ${localizedAvailability(tech.availabilityEnum(), strings)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                if (isMatch) {
                  Surface(color = SuccessGreenContainer, shape = RoundedCornerShape(50)) {
                    Text(
                      text = strings.adminBestMatchTag,
                      style = MaterialTheme.typography.labelSmall,
                      color = SuccessGreen,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }
    },
    confirmButton = {},
    dismissButton = { TextButton(onClick = onDismiss) { Text(strings.closeLabel) } },
  )
}

@Composable
private fun AddTechnicianDialog(
  isBusy: Boolean,
  onAdd: (ownerUid: String, name: String, phone: String, specialty: TechSpecialty) -> Unit,
  onDismiss: () -> Unit,
) {
  val strings = LocalStrings.current
  var name by remember { mutableStateOf("") }
  var phone by remember { mutableStateOf("") }
  var ownerUid by remember { mutableStateOf("") }
  var specialty by remember { mutableStateOf(TechSpecialty.ALL) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(strings.adminAddTechnician) },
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
        OutlinedTextField(
          value = ownerUid,
          onValueChange = { ownerUid = it },
          label = { Text(strings.adminTechUidLabel) },
          supportingText = { Text(strings.adminTechUidHint) },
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
            onAdd(ownerUid, name, phone, specialty)
          }
        },
        enabled = !isBusy,
      ) {
        Text(strings.adminAddTechnician)
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text(strings.closeLabel) } },
  )
}
