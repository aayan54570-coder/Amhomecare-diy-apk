package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ServiceType
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.components.localizedServiceTitle
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldSoft
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.OnChampagneGold
import com.example.ui.theme.SapphireMidnight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun CustomerAiConciergeSheetContent(
  aiState: AiUiState,
  onDiagnose: (issue: String, bitmap: Bitmap?, language: AppLanguage) -> Unit,
  onBookRecommended: (ServiceType, String) -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val strings = LocalStrings.current
  val language = LocalAppLanguage.current

  var issueText by remember { mutableStateOf("") }
  var selectedBitmap by remember { mutableStateOf<Bitmap?>(null) }

  val photoPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        scope.launch {
          selectedBitmap = decodeScaledBitmap(context, uri, maxSizePx = 1024)
        }
      }
    }

  val isRunning = aiState is AiUiState.Loading || aiState is AiUiState.Streaming

  Column(
    modifier =
      Modifier.fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, ChampagneGold),
          modifier = Modifier.size(38.dp),
        ) {
          Box(
            modifier =
              Modifier.background(Brush.linearGradient(listOf(CobaltPrimary, SapphireMidnight))),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              Icons.Rounded.AutoAwesome,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(20.dp),
            )
          }
        }
        Spacer(Modifier.width(10.dp))
        Column {
          Text(
            text = strings.aiSheetTitle,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = strings.conciergeBadge,
            style = MaterialTheme.typography.labelSmall,
            color = OnChampagneGold,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }
      TextButton(onClick = onDismiss) { Text(strings.closeLabel) }
    }

    Text(
      text = strings.aiDisclaimer,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      strings.aiSymptomPresets.forEach { preset ->
        AssistChip(
          onClick = { issueText = preset },
          label = { Text(preset, style = MaterialTheme.typography.labelSmall) },
        )
      }
    }

    OutlinedTextField(
      value = issueText,
      onValueChange = { issueText = it },
      placeholder = { Text(strings.aiIssueHint) },
      minLines = 2,
      maxLines = 4,
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier.fillMaxWidth().testTag("ai_issue_input"),
    )

    selectedBitmap?.let { bmp ->
      Box(modifier = Modifier.fillMaxWidth()) {
        Image(
          bitmap = bmp.asImageBitmap(),
          contentDescription = strings.aiAttachPhoto,
          contentScale = ContentScale.Crop,
          modifier =
            Modifier.fillMaxWidth()
              .height(150.dp)
              .clip(RoundedCornerShape(14.dp)),
        )
        IconButton(
          onClick = { selectedBitmap = null },
          modifier = Modifier.align(Alignment.TopEnd).padding(4.dp),
        ) {
          Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
            shape = RoundedCornerShape(50),
          ) {
            Icon(
              Icons.Rounded.Close,
              contentDescription = strings.aiRemovePhoto,
              modifier = Modifier.padding(6.dp).size(18.dp),
            )
          }
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      OutlinedButton(
        onClick = {
          photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
          )
        },
        enabled = !isRunning,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.height(48.dp),
      ) {
        Icon(Icons.Rounded.AddPhotoAlternate, null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(strings.aiAttachPhoto, style = MaterialTheme.typography.labelMedium)
      }

      Button(
        onClick = { onDiagnose(issueText, selectedBitmap, language) },
        enabled = !isRunning && (issueText.isNotBlank() || selectedBitmap != null),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.weight(1f).height(48.dp).testTag("ai_diagnose_button"),
      ) {
        if (aiState is AiUiState.Loading) {
          CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            color = MaterialTheme.colorScheme.onPrimary,
            strokeWidth = 2.dp,
          )
          Spacer(Modifier.width(8.dp))
          Text(strings.aiAnalyzingLabel, style = MaterialTheme.typography.labelMedium)
        } else {
          Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(strings.aiAnalyzeAction, style = MaterialTheme.typography.labelLarge)
        }
      }
    }

    when (aiState) {
      is AiUiState.Idle -> Unit
      is AiUiState.Loading -> {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = ChampagneGoldSoft.copy(alpha = 0.7f),
          border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.5f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp)
            Spacer(Modifier.width(12.dp))
            Text(strings.aiAnalyzingLabel, style = MaterialTheme.typography.bodyMedium)
          }
        }
      }
      is AiUiState.Streaming, is AiUiState.Success -> {
        val text =
          if (aiState is AiUiState.Streaming) aiState.text else (aiState as AiUiState.Success).text
        val recommended =
          if (aiState is AiUiState.Streaming) aiState.recommendedService
          else (aiState as AiUiState.Success).recommendedService

        Surface(
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
          border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.5f)),
          modifier = Modifier.fillMaxWidth().testTag("ai_response_card"),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                Icons.Rounded.HealthAndSafety,
                null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text =
                  if (recommended != null) localizedServiceTitle(recommended, strings)
                  else strings.aiSheetTitle,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
              )
            }
            Text(
              text = text,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            if (aiState is AiUiState.Success && recommended != null) {
              Button(
                onClick = {
                  val noteSummary = issueText.trim().ifBlank { text.take(180) }
                  onBookRecommended(recommended, noteSummary)
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ai_book_recommended"),
              ) {
                Icon(Icons.Rounded.EventAvailable, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                  text = "${strings.aiBookRecommended}: ${localizedServiceTitle(recommended, strings)}",
                  style = MaterialTheme.typography.labelLarge,
                )
              }
            }
          }
        }
      }
      is AiUiState.Error -> {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.errorContainer,
          modifier = Modifier.fillMaxWidth().testTag("ai_error_card"),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              Icons.Rounded.ErrorOutline,
              null,
              tint = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
              text = aiState.message,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
            )
          }
        }
      }
    }

    Spacer(Modifier.height(18.dp))
  }
}

@Composable
fun TechnicianAiGuideSheetContent(
  serviceType: ServiceType,
  issueNotes: String,
  aiState: AiUiState,
  onDismiss: () -> Unit,
) {
  val strings = LocalStrings.current

  Column(
    modifier =
      Modifier.fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = strings.aiTechSheetTitle,
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = localizedServiceTitle(serviceType, strings),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
        )
      }
      TextButton(onClick = onDismiss) { Text(strings.closeLabel) }
    }

    if (issueNotes.isNotBlank()) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = issueNotes,
          style = MaterialTheme.typography.bodySmall,
          modifier = Modifier.padding(12.dp),
        )
      }
    }

    when (aiState) {
      is AiUiState.Idle, is AiUiState.Loading -> {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = ChampagneGoldSoft.copy(alpha = 0.7f),
          border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.5f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp)
            Spacer(Modifier.width(12.dp))
            Text(strings.aiAnalyzingLabel, style = MaterialTheme.typography.bodyMedium)
          }
        }
      }
      is AiUiState.Streaming, is AiUiState.Success -> {
        val text =
          if (aiState is AiUiState.Streaming) aiState.text else (aiState as AiUiState.Success).text
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
          border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.45f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(14.dp),
          )
        }
      }
      is AiUiState.Error -> {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.errorContainer,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = aiState.message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(14.dp),
          )
        }
      }
    }

    Spacer(Modifier.height(18.dp))
  }
}

private suspend fun decodeScaledBitmap(context: Context, uri: Uri, maxSizePx: Int): Bitmap? =
  withContext(Dispatchers.IO) {
    try {
      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      context.contentResolver.openInputStream(uri)?.use { input ->
        BitmapFactory.decodeStream(input, null, bounds)
      }
      var sampleSize = 1
      val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
      while (maxDim / sampleSize > maxSizePx) {
        sampleSize *= 2
      }
      val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
      context.contentResolver.openInputStream(uri)?.use { input ->
        BitmapFactory.decodeStream(input, null, opts)
      }
    } catch (_: Exception) {
      null
    }
  }
