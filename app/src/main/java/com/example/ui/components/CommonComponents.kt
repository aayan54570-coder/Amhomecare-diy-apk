package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.HomeRepairService
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BookingStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.ServiceType
import com.example.data.model.TechAvailability
import com.example.data.model.TechSpecialty
import com.example.data.model.WorkspaceRole
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldLight
import com.example.ui.theme.ChampagneGoldSoft
import com.example.ui.theme.CobaltDeep
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.ErrorCrimsonContainer
import com.example.ui.theme.OnChampagneGold
import com.example.ui.theme.SapphireMidnight
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenContainer
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.absoluteValue

@Composable
fun LanguagePillSelector(
  currentLanguage: AppLanguage,
  onSelectLanguage: (AppLanguage) -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(50),
    color = MaterialTheme.colorScheme.surfaceVariant,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = modifier.testTag("language_toggle_button"),
  ) {
    Row(
      modifier = Modifier.padding(3.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      AppLanguage.entries.forEach { lang ->
        val selected = lang == currentLanguage
        val bg by
          animateColorAsState(
            targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
            label = "langBg",
          )
        val fg by
          animateColorAsState(
            targetValue =
              if (selected) MaterialTheme.colorScheme.onPrimary
              else MaterialTheme.colorScheme.onSurfaceVariant,
            label = "langFg",
          )
        Surface(
          shape = RoundedCornerShape(50),
          color = bg,
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(50))
              .clickable { onSelectLanguage(lang) }
              .testTag("language_option_${lang.code.lowercase()}"),
        ) {
          Text(
            text = lang.shortBadge,
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          )
        }
      }
    }
  }
}

@Composable
fun AmHomecareWorkspaceHeader(
  activeWorkspace: WorkspaceRole,
  onSelectWorkspace: (WorkspaceRole) -> Unit,
  onSelectLanguage: (AppLanguage) -> Unit,
  onSignOut: () -> Unit,
) {
  val strings = LocalStrings.current
  val currentLanguage = LocalAppLanguage.current

  Surface(
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 1.dp,
    shadowElevation = 4.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.2.dp, ChampagneGoldLight.copy(alpha = 0.85f)),
              shadowElevation = 3.dp,
              modifier = Modifier.size(38.dp),
            ) {
              Box(
                modifier =
                  Modifier.background(
                    Brush.linearGradient(listOf(CobaltPrimary, SapphireMidnight))
                  ),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Rounded.AcUnit,
                  contentDescription = strings.appName,
                  tint = Color.White,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
            Spacer(Modifier.width(10.dp))
            Column {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                  text = strings.appName,
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 0.6.sp,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(6.dp))
                Surface(
                  color = ChampagneGoldSoft,
                  shape = RoundedCornerShape(50),
                  border = BorderStroke(0.75.dp, ChampagneGold.copy(alpha = 0.45f)),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Verified,
                    contentDescription = null,
                    tint = OnChampagneGold,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp).size(11.dp),
                  )
                }
              }
              Text(
                text = strings.brandTagline,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            LanguagePillSelector(
              currentLanguage = currentLanguage,
              onSelectLanguage = onSelectLanguage,
            )
            IconButton(
              onClick = onSignOut,
              modifier = Modifier.testTag("sign_out_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.Logout,
                contentDescription = strings.signOut,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }

        Spacer(Modifier.height(10.dp))

        Surface(
          shape = RoundedCornerShape(15.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            WorkspaceRoleChip(
              label = strings.roleCustomer,
              icon = Icons.Rounded.HomeRepairService,
              selected = activeWorkspace == WorkspaceRole.CUSTOMER,
              onClick = { onSelectWorkspace(WorkspaceRole.CUSTOMER) },
              testTag = "role_tab_customer",
              modifier = Modifier.weight(1f),
            )
            WorkspaceRoleChip(
              label = strings.roleTechnician,
              icon = Icons.Rounded.Build,
              selected = activeWorkspace == WorkspaceRole.TECHNICIAN,
              onClick = { onSelectWorkspace(WorkspaceRole.TECHNICIAN) },
              testTag = "role_tab_technician",
              modifier = Modifier.weight(1f),
            )
            WorkspaceRoleChip(
              label = strings.roleAdmin,
              icon = Icons.Rounded.AdminPanelSettings,
              selected = activeWorkspace == WorkspaceRole.ADMIN,
              onClick = { onSelectWorkspace(WorkspaceRole.ADMIN) },
              testTag = "role_tab_admin",
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(1.5.dp)
            .background(
              Brush.horizontalGradient(
                listOf(
                  Color.Transparent,
                  ChampagneGold.copy(alpha = 0.45f),
                  CobaltPrimary.copy(alpha = 0.45f),
                  Color.Transparent,
                )
              )
            )
      )
    }
  }
}

@Composable
private fun WorkspaceRoleChip(
  label: String,
  icon: ImageVector,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  val bgColor by
    animateColorAsState(
      targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
      label = "roleBg",
    )
  val contentColor by
    animateColorAsState(
      targetValue =
        if (selected) MaterialTheme.colorScheme.onPrimary
        else MaterialTheme.colorScheme.onSurfaceVariant,
      label = "roleContent",
    )

  Surface(
    shape = RoundedCornerShape(11.dp),
    color = bgColor,
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(11.dp))
        .clickable(onClick = onClick)
        .testTag(testTag),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = contentColor,
        modifier = Modifier.size(16.dp),
      )
      Spacer(Modifier.width(5.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = contentColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun BookingStatusBadge(status: BookingStatus) {
  val strings = LocalStrings.current
  val (bg, fg) =
    when (status) {
      BookingStatus.REQUESTED -> WarningAmberContainer to WarningAmber
      BookingStatus.ASSIGNED ->
        MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
      BookingStatus.EN_ROUTE ->
        MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.tertiary
      BookingStatus.IN_PROGRESS -> MaterialTheme.colorScheme.primaryContainer to CobaltDeep
      BookingStatus.COMPLETED -> SuccessGreenContainer to SuccessGreen
      BookingStatus.CANCELLED -> ErrorCrimsonContainer to ErrorCrimson
    }
  Surface(color = bg, shape = RoundedCornerShape(50)) {
    Text(
      text = localizedBookingStatus(status, strings),
      style = MaterialTheme.typography.labelSmall,
      color = fg,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun PaymentStatusBadge(paymentStatus: PaymentStatus) {
  val strings = LocalStrings.current
  val (bg, fg) =
    when (paymentStatus) {
      PaymentStatus.PAID -> SuccessGreenContainer to SuccessGreen
      PaymentStatus.PENDING -> WarningAmberContainer to WarningAmber
    }
  Surface(color = bg, shape = RoundedCornerShape(50)) {
    Text(
      text =
        if (paymentStatus == PaymentStatus.PAID) strings.paymentPaid else strings.paymentPending,
      style = MaterialTheme.typography.labelSmall,
      color = fg,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun BookingTrackingStepper(status: BookingStatus) {
  val strings = LocalStrings.current
  if (status == BookingStatus.CANCELLED) {
    Surface(
      color = ErrorCrimsonContainer,
      shape = RoundedCornerShape(10.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Text(
        text = strings.statusCancelled,
        style = MaterialTheme.typography.labelMedium,
        color = ErrorCrimson,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
      )
    }
    return
  }

  val stages =
    listOf(
      BookingStatus.REQUESTED to strings.statusRequested,
      BookingStatus.ASSIGNED to strings.statusAssigned,
      BookingStatus.EN_ROUTE to strings.statusEnRoute,
      BookingStatus.IN_PROGRESS to strings.statusInProgress,
      BookingStatus.COMPLETED to strings.statusCompleted,
    )
  val activeIndex = stages.indexOfFirst { it.first == status }.coerceAtLeast(0)

  Column(modifier = Modifier.fillMaxWidth()) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
      stages.forEachIndexed { idx, _ ->
        val reached = idx <= activeIndex
        val isCurrent = idx == activeIndex && status != BookingStatus.COMPLETED
        Box(
          modifier =
            Modifier.size(if (isCurrent) 24.dp else 18.dp)
              .clip(CircleShape)
              .background(
                when {
                  isCurrent -> MaterialTheme.colorScheme.primaryContainer
                  reached -> MaterialTheme.colorScheme.primary
                  else -> MaterialTheme.colorScheme.outlineVariant
                }
              ),
          contentAlignment = Alignment.Center,
        ) {
          if (isCurrent) {
            Box(
              modifier =
                Modifier.size(12.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.primary)
            )
          } else if (idx < activeIndex || status == BookingStatus.COMPLETED) {
            Icon(
              imageVector = Icons.Rounded.Check,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(11.dp),
            )
          }
        }
        if (idx < stages.lastIndex) {
          Box(
            modifier =
              Modifier.weight(1f)
                .height(3.dp)
                .background(
                  if (idx < activeIndex) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.outlineVariant
                )
          )
        }
      }
    }
    Spacer(Modifier.height(6.dp))
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
      stages.forEachIndexed { idx, (_, label) ->
        val reached = idx <= activeIndex
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color =
            if (reached) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
          fontWeight = if (idx == activeIndex) FontWeight.Bold else FontWeight.Normal,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

fun servicePinFromId(bookingId: String): String {
  val code = (bookingId.hashCode().absoluteValue % 9000) + 1000
  return code.toString()
}

fun formatTimestampShort(timestamp: Timestamp?): String {
  val date = (timestamp ?: Timestamp.now()).toDate()
  return SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(date)
}

fun localizedServiceTitle(type: ServiceType, strings: AppStrings): String =
  when (type) {
    ServiceType.AC_REPAIR -> strings.serviceAcRepair
    ServiceType.AC_INSTALLATION -> strings.serviceAcInstall
    ServiceType.FRIDGE_REPAIR -> strings.serviceFridgeRepair
    ServiceType.WASHING_MACHINE_REPAIR -> strings.serviceWasherRepair
  }

fun localizedServiceDesc(type: ServiceType, strings: AppStrings): String =
  when (type) {
    ServiceType.AC_REPAIR -> strings.serviceAcRepairDesc
    ServiceType.AC_INSTALLATION -> strings.serviceAcInstallDesc
    ServiceType.FRIDGE_REPAIR -> strings.serviceFridgeRepairDesc
    ServiceType.WASHING_MACHINE_REPAIR -> strings.serviceWasherRepairDesc
  }

fun localizedServiceInclusions(type: ServiceType, strings: AppStrings): List<String> =
  when (type) {
    ServiceType.AC_REPAIR -> strings.acRepairInclusions
    ServiceType.AC_INSTALLATION -> strings.acInstallInclusions
    ServiceType.FRIDGE_REPAIR -> strings.fridgeRepairInclusions
    ServiceType.WASHING_MACHINE_REPAIR -> strings.washerRepairInclusions
  }

fun localizedPaymentMethod(method: PaymentMethod, strings: AppStrings): String =
  when (method) {
    PaymentMethod.UPI -> strings.payUpi
    PaymentMethod.CARD -> strings.payCard
    PaymentMethod.NET_BANKING -> strings.payNetBanking
    PaymentMethod.CASH_ON_SERVICE -> strings.payCashOnService
  }

fun localizedBookingStatus(status: BookingStatus, strings: AppStrings): String =
  when (status) {
    BookingStatus.REQUESTED -> strings.statusRequested
    BookingStatus.ASSIGNED -> strings.statusAssigned
    BookingStatus.EN_ROUTE -> strings.statusEnRoute
    BookingStatus.IN_PROGRESS -> strings.statusInProgress
    BookingStatus.COMPLETED -> strings.statusCompleted
    BookingStatus.CANCELLED -> strings.statusCancelled
  }

fun localizedAvailability(availability: TechAvailability, strings: AppStrings): String =
  when (availability) {
    TechAvailability.AVAILABLE -> strings.availAvailable
    TechAvailability.BUSY -> strings.availBusy
    TechAvailability.OFFLINE -> strings.availOffline
  }

fun localizedSpecialty(specialty: TechSpecialty, strings: AppStrings): String =
  when (specialty) {
    TechSpecialty.AC_REPAIR -> strings.serviceAcRepair
    TechSpecialty.AC_INSTALLATION -> strings.serviceAcInstall
    TechSpecialty.FRIDGE_REPAIR -> strings.serviceFridgeRepair
    TechSpecialty.WASHING_MACHINE_REPAIR -> strings.serviceWasherRepair
    TechSpecialty.ALL -> strings.specialtyAll
  }
