package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.ServiceType
import com.example.i18n.AppLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val TAG = "HomecareAiVM"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES =
  listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
  )

private val SERVICE_TAG_REGEX =
  Regex("\\[SERVICE:\\s*(AC_REPAIR|AC_INSTALLATION|FRIDGE_REPAIR|WASHING_MACHINE_REPAIR)\\s*]")

sealed interface AiUiState {
  data object Idle : AiUiState
  data object Loading : AiUiState
  data class Streaming(val text: String, val recommendedService: ServiceType?) : AiUiState
  data class Success(val text: String, val recommendedService: ServiceType?) : AiUiState
  data class Error(val message: String) : AiUiState
}

class HomecareAiViewModel : ViewModel() {

  private val conciergeSystemInstruction = content {
    text(
      """
      You are the AM HOMECARE Master Appliance Concierge.
      You help homeowners and field technicians with AC Repair, AC Installation, Fridge Repair, and Washing Machine Repair.
      Always prioritize electrical and water safety first.
      Give concise, structured, practical guidance in bullet points.
      Never claim to have dispatched a technician yourself; guide the user clearly.
      When advising a customer, end your response on a new line with exactly one service tag from:
      [SERVICE: AC_REPAIR]
      [SERVICE: AC_INSTALLATION]
      [SERVICE: FRIDGE_REPAIR]
      [SERVICE: WASHING_MACHINE_REPAIR]
      """.trimIndent()
    )
  }

  private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
    Firebase.ai.generativeModel(
      modelName = modelName,
      systemInstruction = conciergeSystemInstruction,
      generationConfig =
        generationConfig {
          maxOutputTokens = 2048
          thinkingConfig = thinkingConfig { thinkingLevel = level }
        },
    )

  private val primaryModel by lazy {
    createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
  }

  private val fallbackModel by lazy {
    createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
  }

  private val _customerAiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
  val customerAiState: StateFlow<AiUiState> = _customerAiState.asStateFlow()

  private val _techAiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
  val techAiState: StateFlow<AiUiState> = _techAiState.asStateFlow()

  private fun isTransientAiFailure(e: Exception): Boolean {
    if (e is RequestTimeoutException || e is QuotaExceededException) {
      return true
    }
    if (e is ServerException) {
      val message = e.message.orEmpty().lowercase()
      if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
        return false
      }
      return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
        TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
    }
    return false
  }

  private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
    try {
      return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isTransientAiFailure(e)) {
        throw e
      }
      Log.w(TAG, "Primary model hit transient error; falling back", e)
    }
    return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
  }

  fun diagnoseCustomerIssue(issueText: String, photo: Bitmap?, language: AppLanguage) {
    val cleanedIssue = issueText.trim()
    if (cleanedIssue.isEmpty() && photo == null) return

    val languageName =
      when (language) {
        AppLanguage.EN -> "English"
        AppLanguage.HI -> "Hindi (हिन्दी)"
        AppLanguage.KN -> "Kannada (ಕನ್ನಡ)"
      }

    val prompt = content {
      if (photo != null) {
        image(photo)
      }
      text(
        """
        Respond in $languageName.
        Customer appliance concern: ${cleanedIssue.ifEmpty { "Please inspect the attached appliance photo." }}

        Provide:
        1. Quick Safety Check
        2. Likely Cause
        3. Safe Home Checks (before technician arrival)
        4. Estimated Visit Scope (AC Repair ₹599, AC Installation ₹1499, Fridge Repair ₹499, or Washing Machine Repair ₹549)
        End with the single matching [SERVICE: ...] tag.
        """.trimIndent()
      )
    }

    viewModelScope.launch {
      _customerAiState.value = AiUiState.Loading
      try {
        val rawResponse = runWithFallback { model ->
          val buffer = StringBuilder()
          model.generateContentStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
              buffer.append(delta)
              val (display, service) = parseServiceTag(buffer.toString())
              _customerAiState.value = AiUiState.Streaming(display, service)
            }
          }
          buffer.toString()
        }
        if (rawResponse.isBlank()) {
          _customerAiState.value = AiUiState.Error("Gemini returned an empty response.")
        } else {
          val (display, detected) = parseServiceTag(rawResponse)
          val fallbackService = detected ?: inferServiceFromText(cleanedIssue)
          _customerAiState.value = AiUiState.Success(display, fallbackService)
        }
      } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Customer AI diagnosis timed out after fallback", e)
        _customerAiState.value =
          AiUiState.Error("AI analysis timed out. Please try again.")
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Customer AI diagnosis failed", e)
        _customerAiState.value =
          AiUiState.Error(e.localizedMessage ?: "Unable to reach Gemini AI.")
      }
    }
  }

  fun generateTechnicianChecklist(
    serviceType: ServiceType,
    issueNotes: String,
    language: AppLanguage,
  ) {
    val languageName =
      when (language) {
        AppLanguage.EN -> "English"
        AppLanguage.HI -> "Hindi (हिन्दी)"
        AppLanguage.KN -> "Kannada (ಕನ್ನಡ)"
      }

    val prompt = content {
      text(
        """
        Respond in $languageName.
        Field technician assignment:
        - Service: ${serviceType.name}
        - Customer notes: ${issueNotes.ifBlank { "Routine inspection & servicing" }}

        Provide a concise White-Glove Field Diagnostic Checklist:
        1. Safety & Power Isolation
        2. Step-by-Step Inspection Sequence
        3. Tools & Likely Spare Parts to Carry
        4. Post-Repair Verification & Clean-up
        """.trimIndent()
      )
    }

    viewModelScope.launch {
      _techAiState.value = AiUiState.Loading
      try {
        val rawResponse = runWithFallback { model ->
          val buffer = StringBuilder()
          model.generateContentStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
              buffer.append(delta)
              val clean = buffer.toString().replace(SERVICE_TAG_REGEX, "").trim()
              _techAiState.value = AiUiState.Streaming(clean, serviceType)
            }
          }
          buffer.toString()
        }
        if (rawResponse.isBlank()) {
          _techAiState.value = AiUiState.Error("Gemini returned an empty checklist.")
        } else {
          val clean = rawResponse.replace(SERVICE_TAG_REGEX, "").trim()
          _techAiState.value = AiUiState.Success(clean, serviceType)
        }
      } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Technician AI checklist timed out after fallback", e)
        _techAiState.value =
          AiUiState.Error("AI diagnostic timed out. Please try again.")
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Technician AI checklist failed", e)
        _techAiState.value =
          AiUiState.Error(e.localizedMessage ?: "Unable to generate repair checklist.")
      }
    }
  }

  fun resetCustomerAi() {
    _customerAiState.value = AiUiState.Idle
  }

  fun resetTechAi() {
    _techAiState.value = AiUiState.Idle
  }

  private fun parseServiceTag(raw: String): Pair<String, ServiceType?> {
    val match = SERVICE_TAG_REGEX.find(raw)
    val service =
      match?.groupValues?.getOrNull(1)?.let { tag ->
        ServiceType.entries.firstOrNull { it.name == tag }
      }
    val cleaned = raw.replace(SERVICE_TAG_REGEX, "").trim()
    return cleaned to service
  }

  private fun inferServiceFromText(input: String): ServiceType {
    val lower = input.lowercase()
    return when {
      "install" in lower || "mount" in lower || "new ac" in lower || "इंस्टॉल" in lower ->
        ServiceType.AC_INSTALLATION
      "fridge" in lower || "refrigerator" in lower || "freezer" in lower || "फ्रिज" in lower || "ಫ್ರಿಡ್ಜ್" in lower ->
        ServiceType.FRIDGE_REPAIR
      "wash" in lower || "drum" in lower || "spin" in lower || "वॉशिंग" in lower || "ವಾಷಿಂಗ್" in lower ->
        ServiceType.WASHING_MACHINE_REPAIR
      else -> ServiceType.AC_REPAIR
    }
  }
}
