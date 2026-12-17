package com.example.ui.customer

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CleanHands
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Engineering
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.LocalLaundryService
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import android.graphics.Bitmap
import com.example.ai.AiUiState
import com.example.ai.CustomerAiConciergeSheetContent
import com.example.i18n.AppLanguage
import com.example.R
import com.example.data.model.Booking
import com.example.data.model.BookingStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.ServiceType
import com.example.i18n.LocalStrings
import com.example.ui.components.BookingStatusBadge
import com.example.ui.components.BookingTrackingStepper
import com.example.ui.components.PaymentStatusBadge
import com.example.ui.components.formatTimestampShort
import com.example.ui.components.localizedPaymentMethod
import com.example.ui.components.localizedServiceDesc
import com.example.ui.components.localizedServiceTitle
import com.example.ui.components.servicePinFromId
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldSoft
import com.example.ui.theme.CobaltDeep
import com.example.ui.theme.OnChampagneGold
import com.example.ui.theme.SapphireMidnight
import com.example.ui.viewmodel.UiState

private enum class ServiceFilterCategory {
  ALL,
  AC,
  FRIDGE,
  WASHER,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerScreen(
  bookingsState: UiState<List<Booking>>,
  defaultUserName: String,
  isBusy: Boolean,
  aiState: AiUiState,
  onDiagnoseWithAi: (issue: String, bitmap: Bitmap?, language: AppLanguage) -> Unit,
  onResetAi: () -> Unit,
  onCreateBooking: (
    customerName: String,
    customerPhone: String,
    address: String,
    serviceType: ServiceType,
    issueNotes: String,
    scheduledDate: String,
    scheduledSlot: String,
    paymentMethod: PaymentMethod,
    estimatedPriceInr: Int,
    onDone: () -> Unit,
  ) -> Unit,
  onPayBooking: (bookingId: String, method: PaymentMethod) -> Unit,
  onCancelBooking: (bookingId: String) -> Unit,
) {
  val strings = LocalStrings.current
  var selectedTab by remember { mutableIntStateOf(0) }
  var showAiSheet by remember { mutableStateOf(false) }
  var detailTargetService by remember { mutableStateOf<ServiceType?>(null) }
  var bookingTargetService by remember { mutableStateOf<ServiceType?>(null) }
  var bookingInitialNotes by remember { mutableStateOf("") }
  var payTargetBooking by remember { mutableStateOf<Booking?>(null) }
  var invoiceTargetBooking by remember { mutableStateOf<Booking?>(null) }

  var searchQuery by remember { mutableStateOf("") }
  var selectedCategory by remember { mutableStateOf(ServiceFilterCategory.ALL) }

  val bookingsList = (bookingsState as? UiState.Success)?.data ?: emptyList()
  val activeCount =
    bookingsList.count {
      it.statusEnum() != BookingStatus.COMPLETED && it.statusEnum() != BookingStatus.CANCELLED
    }

  val filteredServices =
    remember(searchQuery, selectedCategory, strings) {
      ServiceType.entries.filter { type ->
        val matchesCategory =
          when (selectedCategory) {
            ServiceFilterCategory.ALL -> true
            ServiceFilterCategory.AC ->
              type == ServiceType.AC_REPAIR || type == ServiceType.AC_INSTALLATION
            ServiceFilterCategory.FRIDGE -> type == ServiceType.FRIDGE_REPAIR
            ServiceFilterCategory.WASHER -> type == ServiceType.WASHING_MACHINE_REPAIR
          }
        val query = searchQuery.trim().lowercase()
        val matchesQuery =
          query.isEmpty() ||
            localizedServiceTitle(type, strings).lowercase().contains(query) ||
            localizedServiceDesc(type, strings).lowercase().contains(query)
        matchesCategory && matchesQuery
      }
    }

  Column(modifier = Modifier.fillMaxSize()) {
    TabRow(
      selectedTabIndex = selectedTab,
      containerColor = MaterialTheme.colorScheme.surface,
      contentColor = MaterialTheme.colorScheme.primary,
    ) {
      Tab(
        selected = selectedTab == 0,
        onClick = { selectedTab = 0 },
        text = { Text(strings.navServices, fontWeight = FontWeight.SemiBold) },
        modifier = Modifier.testTag("customer_tab_services"),
      )
      Tab(
        selected = selectedTab == 1,
        onClick = { selectedTab = 1 },
        text = {
          val badge = if (activeCount > 0) " ($activeCount)" else ""
          Text("${strings.navMyBookings}$badge", fontWeight = FontWeight.SemiBold)
        },
        modifier = Modifier.testTag("customer_tab_tracking"),
      )
    }

    if (selectedTab == 0) {
      LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
      ) {
        item { CustomerHeroBanner() }

        item {
          AiConciergeBannerCard(
            onOpenAi = { showAiSheet = true }
          )
        }

        item {
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(strings.searchServicesHint) },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            trailingIcon = {
              if (searchQuery.isNotEmpty()) {
                IconButton(onClick = { searchQuery = "" }) {
                  Icon(Icons.Rounded.Close, strings.closeLabel)
                }
              }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().testTag("service_search_input"),
          )
        }

        item {
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            val chips =
              listOf(
                ServiceFilterCategory.ALL to strings.filterAllServices,
                ServiceFilterCategory.AC to strings.filterAcCare,
                ServiceFilterCategory.FRIDGE to strings.filterFridge,
                ServiceFilterCategory.WASHER to strings.filterWasher,
              )
            chips.forEach { (cat, label) ->
              FilterChip(
                selected = selectedCategory == cat,
                onClick = { selectedCategory = cat },
                label = { Text(label) },
                colors =
                  FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                  ),
              )
            }
          }
        }

        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = strings.ourServices,
              style = MaterialTheme.typography.headlineSmall,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Surface(
              color = ChampagneGoldSoft,
              shape = RoundedCornerShape(50),
              border = BorderStroke(0.8.dp, ChampagneGold.copy(alpha = 0.5f)),
            ) {
              Text(
                text = strings.transparentPricingTag,
                style = MaterialTheme.typography.labelSmall,
                color = OnChampagneGold,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
          }
        }

        items(filteredServices, key = { it.name }) { service ->
          ServiceCatalogCard(
            serviceType = service,
            onCardClick = { detailTargetService = service },
            onBookClick = { bookingTargetService = service },
          )
        }

        item { LuxuryConciergePromiseCard() }
      }
    } else {
      CustomerTrackingView(
        bookingsState = bookingsState,
        onPayClick = { payTargetBooking = it },
        onCancelClick = { onCancelBooking(it.id) },
        onInvoiceClick = { invoiceTargetBooking = it },
        onBookAgain = { service -> bookingTargetService = service },
        onExploreServices = { selectedTab = 0 },
      )
    }
  }

  detailTargetService?.let { service ->
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = { detailTargetService = null },
      sheetState = sheetState,
      containerColor = MaterialTheme.colorScheme.surface,
    ) {
      ServiceDetailSheetContent(
        serviceType = service,
        onBookNow = {
          detailTargetService = null
          bookingTargetService = service
        },
        onDismiss = { detailTargetService = null },
      )
    }
  }

  bookingTargetService?.let { service ->
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = {
        bookingTargetService = null
        bookingInitialNotes = ""
      },
      sheetState = sheetState,
      containerColor = MaterialTheme.colorScheme.surface,
    ) {
      BookingCheckoutSheet(
        serviceType = service,
        defaultName = defaultUserName,
        initialNotes = bookingInitialNotes,
        isBusy = isBusy,
        onConfirm = { name, phone, address, notes, date, slot, method, finalPrice ->
          onCreateBooking(name, phone, address, service, notes, date, slot, method, finalPrice) {
            bookingTargetService = null
            bookingInitialNotes = ""
            selectedTab = 1
          }
        },
        onDismiss = {
          bookingTargetService = null
          bookingInitialNotes = ""
        },
      )
    }
  }

  if (showAiSheet) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = {
        showAiSheet = false
        onResetAi()
      },
      sheetState = sheetState,
      containerColor = MaterialTheme.colorScheme.surface,
    ) {
      CustomerAiConciergeSheetContent(
        aiState = aiState,
        onDiagnose = onDiagnoseWithAi,
        onBookRecommended = { service, noteSummary ->
          showAiSheet = false
          onResetAi()
          bookingInitialNotes = noteSummary
          bookingTargetService = service
        },
        onDismiss = {
          showAiSheet = false
          onResetAi()
        },
      )
    }
  }

  payTargetBooking?.let { booking ->
    PaymentDialog(
      booking = booking,
      isBusy = isBusy,
      onConfirmPay = { method ->
        onPayBooking(booking.id, method)
        payTargetBooking = null
      },
      onDismiss = { payTargetBooking = null },
    )
  }

  invoiceTargetBooking?.let { booking ->
    BookingInvoiceDialog(
      booking = booking,
      onBookAgain = {
        invoiceTargetBooking = null
        bookingTargetService = booking.serviceEnum()
      },
      onDismiss = { invoiceTargetBooking = null },
    )
  }
}

@Composable
private fun CustomerHeroBanner() {
  val strings = LocalStrings.current
  Surface(
    shape = RoundedCornerShape(24.dp),
    shadowElevation = 6.dp,
    border = BorderStroke(1.2.dp, ChampagneGold.copy(alpha = 0.55f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Box(modifier = Modifier.fillMaxWidth().height(194.dp)) {
      Image(
        painter = painterResource(id = R.drawable.img_hero_homecare),
        contentDescription = strings.heroTitle,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(
              Brush.horizontalGradient(
                colors =
                  listOf(
                    SapphireMidnight.copy(alpha = 0.94f),
                    CobaltDeep.copy(alpha = 0.68f),
                    Color.Transparent,
                  )
              )
            )
      )
      Column(
        modifier = Modifier.align(Alignment.CenterStart).padding(18.dp).fillMaxWidth(0.84f),
        verticalArrangement = Arrangement.spacedBy(7.dp),
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Surface(
            color = ChampagneGoldSoft,
            shape = RoundedCornerShape(50),
            border = BorderStroke(0.8.dp, ChampagneGold),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                Icons.Rounded.WorkspacePremium,
                null,
                tint = OnChampagneGold,
                modifier = Modifier.size(12.dp),
              )
              Spacer(Modifier.width(4.dp))
              Text(
                text = strings.conciergeBadge,
                style = MaterialTheme.typography.labelSmall,
                color = OnChampagneGold,
                fontWeight = FontWeight.Bold,
              )
            }
          }
          Surface(color = Color.White.copy(alpha = 0.18f), shape = RoundedCornerShape(50)) {
            Text(
              text = strings.heroBadge,
              style = MaterialTheme.typography.labelSmall,
              color = Color.White,
              modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            )
          }
        }
        Text(
          text = strings.heroTitle,
          style = MaterialTheme.typography.headlineSmall,
          color = Color.White,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = strings.heroSubtitle,
          style = MaterialTheme.typography.bodySmall,
          color = Color.White.copy(alpha = 0.92f),
        )
        Spacer(Modifier.height(2.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          HeroBadgeChip(icon = Icons.Rounded.Shield, label = strings.warrantyTag)
          HeroBadgeChip(icon = Icons.Rounded.Verified, label = strings.verifiedTechTag)
        }
      }
    }
  }
}

@Composable
private fun AiConciergeBannerCard(onOpenAi: () -> Unit) {
  val strings = LocalStrings.current
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = ChampagneGoldSoft.copy(alpha = 0.72f),
    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.65f)),
    shadowElevation = 2.dp,
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(18.dp))
        .clickable(onClick = onOpenAi)
        .testTag("open_ai_concierge_button"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(40.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = strings.aiConciergeBannerTitle,
            tint = Color.White,
            modifier = Modifier.size(20.dp),
          )
        }
      }
      Spacer(Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = strings.aiConciergeBannerTitle,
          style = MaterialTheme.typography.titleSmall,
          color = OnChampagneGold,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = strings.aiConciergeBannerDesc,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(Modifier.width(8.dp))
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.primary,
      ) {
        Text(
          text = strings.aiConciergeButton,
          style = MaterialTheme.typography.labelMedium,
          color = Color.White,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
        )
      }
    }
  }
}

@Composable
private fun LuxuryConciergePromiseCard() {
  val strings = LocalStrings.current
  Surface(
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.45f)),
    shadowElevation = 3.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
          color = ChampagneGoldSoft,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(0.8.dp, ChampagneGold.copy(alpha = 0.5f)),
        ) {
          Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = OnChampagneGold,
            modifier = Modifier.padding(6.dp).size(16.dp),
          )
        }
        Spacer(Modifier.width(10.dp))
        Text(
          text = strings.luxuryPromiseTitle,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
        )
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        PromisePill(
          icon = Icons.Rounded.CleanHands,
          label = strings.promiseHygiene,
          modifier = Modifier.weight(1f),
        )
        PromisePill(
          icon = Icons.Rounded.Shield,
          label = strings.promiseWarranty,
          modifier = Modifier.weight(1f),
        )
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        PromisePill(
          icon = Icons.Rounded.ReceiptLong,
          label = strings.promiseFixedQuote,
          modifier = Modifier.weight(1f),
        )
        PromisePill(
          icon = Icons.Rounded.Verified,
          label = strings.promisePriorityDispatch,
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

@Composable
private fun PromisePill(icon: ImageVector, label: String, modifier: Modifier = Modifier) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(16.dp),
      )
      Spacer(Modifier.width(6.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun HeroBadgeChip(icon: ImageVector, label: String) {
  Surface(color = Color.White.copy(alpha = 0.16f), shape = RoundedCornerShape(50)) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(icon, null, tint = Color.White, modifier = Modifier.size(13.dp))
      Spacer(Modifier.width(4.dp))
      Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White)
    }
  }
}

@Composable
private fun ServiceCatalogCard(
  serviceType: ServiceType,
  onCardClick: () -> Unit,
  onBookClick: () -> Unit,
) {
  val strings = LocalStrings.current
  val imageRes =
    when (serviceType) {
      ServiceType.AC_REPAIR, ServiceType.AC_INSTALLATION -> R.drawable.img_service_ac
      ServiceType.FRIDGE_REPAIR -> R.drawable.img_service_fridge
      ServiceType.WASHING_MACHINE_REPAIR -> R.drawable.img_service_washer
    }
  val serviceIcon =
    when (serviceType) {
      ServiceType.AC_REPAIR, ServiceType.AC_INSTALLATION -> Icons.Rounded.AcUnit
      ServiceType.FRIDGE_REPAIR -> Icons.Rounded.Kitchen
      ServiceType.WASHING_MACHINE_REPAIR -> Icons.Rounded.LocalLaundryService
    }

  Surface(
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    shadowElevation = 2.dp,
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(20.dp))
        .clickable(onClick = onCardClick)
        .testTag("service_card_${serviceType.name.lowercase()}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(modifier = Modifier.size(96.dp).clip(RoundedCornerShape(16.dp))) {
        Image(
          painter = painterResource(id = imageRes),
          contentDescription = localizedServiceTitle(serviceType, strings),
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
        Surface(
          color = MaterialTheme.colorScheme.primary,
          shape = RoundedCornerShape(bottomEnd = 10.dp),
          modifier = Modifier.align(Alignment.TopStart),
        ) {
          Icon(
            imageVector = serviceIcon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.padding(5.dp).size(14.dp),
          )
        }
      }

      Spacer(Modifier.width(14.dp))

      Column(modifier = Modifier.weight(1f)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = localizedServiceTitle(serviceType, strings),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
          )
          Surface(
            color = ChampagneGoldSoft,
            shape = RoundedCornerShape(50),
            border = BorderStroke(0.75.dp, ChampagneGold.copy(alpha = 0.5f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(Icons.Rounded.Star, null, tint = ChampagneGold, modifier = Modifier.size(12.dp))
              Spacer(Modifier.width(2.dp))
              Text(
                "4.9",
                style = MaterialTheme.typography.labelSmall,
                color = OnChampagneGold,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
        Spacer(Modifier.height(3.dp))
        Text(
          text = localizedServiceDesc(serviceType, strings),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = "${strings.startingAt} ₹${serviceType.defaultPriceInr}",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "${serviceType.durationMins} ${strings.minsLabel}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onCardClick, contentPadding = PaddingValues(horizontal = 8.dp)) {
              Text(strings.viewDetails, style = MaterialTheme.typography.labelMedium)
            }
            Button(
              onClick = onBookClick,
              shape = RoundedCornerShape(12.dp),
              contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
              modifier = Modifier.testTag("book_button_${serviceType.name.lowercase()}"),
            ) {
              Text(strings.bookNow, style = MaterialTheme.typography.labelMedium)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CustomerTrackingView(
  bookingsState: UiState<List<Booking>>,
  onPayClick: (Booking) -> Unit,
  onCancelClick: (Booking) -> Unit,
  onInvoiceClick: (Booking) -> Unit,
  onBookAgain: (ServiceType) -> Unit,
  onExploreServices: () -> Unit,
) {
  val strings = LocalStrings.current

  when (bookingsState) {
    is UiState.Loading -> {
      Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          CircularProgressIndicator()
          Spacer(Modifier.height(10.dp))
          Text(strings.loadingLabel, style = MaterialTheme.typography.bodyMedium)
        }
      }
    }
    is UiState.Error -> {
      Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(bookingsState.message, color = MaterialTheme.colorScheme.error)
      }
    }
    is UiState.Success -> {
      val bookings = bookingsState.data
      if (bookings.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.TrackChanges,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(52.dp),
            )
            Text(strings.noBookingsTitle, style = MaterialTheme.typography.titleLarge)
            Text(
              text = strings.noBookingsHint,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = onExploreServices, shape = RoundedCornerShape(12.dp)) {
              Text(strings.bookNow)
            }
          }
        }
      } else {
        LazyColumn(
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
          modifier = Modifier.fillMaxSize(),
        ) {
          item {
            Text(
              text = strings.myBookingsTitle,
              style = MaterialTheme.typography.headlineSmall,
              color = MaterialTheme.colorScheme.onBackground,
            )
          }
          items(bookings, key = { it.id }) { booking ->
            CustomerBookingCard(
              booking = booking,
              onPayClick = { onPayClick(booking) },
              onCancelClick = { onCancelClick(booking) },
              onInvoiceClick = { onInvoiceClick(booking) },
              onBookAgain = { onBookAgain(booking.serviceEnum()) },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun CustomerBookingCard(
  booking: Booking,
  onPayClick: () -> Unit,
  onCancelClick: () -> Unit,
  onInvoiceClick: () -> Unit,
  onBookAgain: () -> Unit,
) {
  val strings = LocalStrings.current
  val status = booking.statusEnum()
  val paymentStatus = booking.paymentStatusEnum()
  val isRoyalVip = booking.issueNotes.contains("[Royal White-Glove]")

  Surface(
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface,
    border =
      BorderStroke(
        if (isRoyalVip) 1.2.dp else 1.dp,
        if (isRoyalVip) ChampagneGold.copy(alpha = 0.65f)
        else MaterialTheme.colorScheme.outlineVariant,
      ),
    shadowElevation = if (isRoyalVip) 4.dp else 2.dp,
    modifier =
      Modifier.fillMaxWidth()
        .animateContentSize(spring())
        .testTag("booking_card_${booking.id}"),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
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
          Text(
            text = "${strings.scheduledForLabel}: ${booking.scheduledDate} • ${booking.scheduledSlot}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        BookingStatusBadge(status = status)
      }

      BookingTrackingStepper(status = status)

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
          shape = RoundedCornerShape(8.dp),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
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
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              fontWeight = FontWeight.Bold,
            )
          }
        }
        Text(
          text = formatTimestampShort(booking.updatedAt ?: booking.createdAt),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Icon(
            Icons.Rounded.Engineering,
            null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text(
            text =
              if (!booking.technicianName.isNullOrBlank()) {
                "${strings.assignedTechnicianLabel}: ${booking.technicianName}"
              } else {
                strings.waitingTechnicianLabel
              },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        Text(
          text = "₹${booking.estimatedPriceInr}",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.Bold,
        )
      }

      if (!booking.technicianNotes.isNullOrBlank()) {
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = "${strings.technicianNotesPrefix}: ${booking.technicianNotes}",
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
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = localizedPaymentMethod(booking.paymentMethodEnum(), strings),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          PaymentStatusBadge(paymentStatus = paymentStatus)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          TextButton(
            onClick = onInvoiceClick,
            contentPadding = PaddingValues(horizontal = 8.dp),
            modifier = Modifier.testTag("invoice_button_${booking.id}"),
          ) {
            Icon(Icons.Rounded.ReceiptLong, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(strings.viewInvoiceAction, style = MaterialTheme.typography.labelMedium)
          }
          if (
            paymentStatus == PaymentStatus.PENDING &&
              status != BookingStatus.COMPLETED &&
              status != BookingStatus.CANCELLED
          ) {
            Button(
              onClick = onPayClick,
              shape = RoundedCornerShape(10.dp),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
              modifier = Modifier.testTag("pay_now_button_${booking.id}"),
            ) {
              Text(strings.payNowAction, style = MaterialTheme.typography.labelMedium)
            }
          }
          if (status == BookingStatus.REQUESTED || status == BookingStatus.ASSIGNED) {
            OutlinedButton(
              onClick = onCancelClick,
              shape = RoundedCornerShape(10.dp),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
              modifier = Modifier.testTag("cancel_booking_button_${booking.id}"),
            ) {
              Text(strings.cancelBookingAction, style = MaterialTheme.typography.labelMedium)
            }
          } else if (status == BookingStatus.COMPLETED || status == BookingStatus.CANCELLED) {
            OutlinedButton(
              onClick = onBookAgain,
              shape = RoundedCornerShape(10.dp),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            ) {
              Text(strings.bookAgainAction, style = MaterialTheme.typography.labelMedium)
            }
          }
        }
      }
    }
  }
}
