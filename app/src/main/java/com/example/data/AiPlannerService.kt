package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiPlannerService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class GeneratedDayPlan(
    val summary: String,
    val slots: List<AiPlanSlot>
)

class AiPlannerService {

    private val dayPlanSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Short 1-sentence summary of the day's routine and macro focus"),
            "slots" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "time" to Schema.string(description = "Clock time like 6:30 AM"),
                        "title" to Schema.string(description = "Concise activity or meal title"),
                        "detail" to Schema.string(description = "Brief actionable detail including protein or duration")
                    )
                ),
                description = "4 to 6 chronological daily slots covering exercise, meals, and supplement timing"
            )
        )
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = dayPlanSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL)
        )
    }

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

    suspend fun generateDayPlan(
        profile: UserProfile,
        metrics: HealthMetrics
    ): GeneratedDayPlan {
        val allergiesText = if (profile.allergies.isEmpty()) "None" else profile.allergies.joinToString(", ")
        val goalLabel = FitnessGoal.fromKey(profile.goal).profileLabel
        val wakeLabel = profile.wakeTime.ifBlank { profile.alarmTime }
        val sleepLabel = profile.sleepTime.ifBlank { "10:30 PM" }
        val workoutContext = if (profile.goesToGym) {
            "Goes to the gym (focus: ${profile.gymFocus}). Suggest real gym machine/dumbbell/barbell exercises matching their intensity."
        } else {
            "Works out at home without gym equipment. Suggest bodyweight, Surya Namaskar, or walking routines."
        }
        val prompt = """
            Create a realistic, practical Indian daily schedule for ${profile.displayName} following these details:
            - Age: ${profile.age}, Sex: ${profile.sex}, Height: ${profile.heightCm} cm, Weight: ${profile.weightKg} kg, Waist: ${profile.waistCm} cm
            - Diet preference: ${profile.dietPreference}
            - Allergies to strictly avoid: $allergiesText
            - Goal: $goalLabel
            - Exercise intensity: ${profile.exerciseLevel}
            - Workout setting: $workoutContext
            - Purchased supplement: ${profile.purchasedSupplement}
            - Custom day window: Wake up at $wakeLabel, Go to sleep at $sleepLabel
            - Target calories: ${metrics.targetKcal} kcal/day, Target protein: ${metrics.targetProteinGrams} g/day
            Provide 5 to 6 chronological slots starting at $wakeLabel and ending before $sleepLabel covering movement/workout, breakfast, lunch, supplement timing, dinner, and wind-down recovery. Keep meals Indian, accessible, and strictly compliant with diet preference and allergies. Avoid medical advice claims.
        """.trimIndent()

        val rawJson = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("AI planner returned an empty response.")
        }

        val json = JSONObject(rawJson)
        val summary = json.optString("summary", "Personalised Indian routine for today.")
        val slotsArray = json.getJSONArray("slots")
        val slots = (0 until slotsArray.length()).mapNotNull { idx ->
            val obj = slotsArray.optJSONObject(idx) ?: return@mapNotNull null
            val time = obj.optString("time").trim()
            val title = obj.optString("title").trim()
            val detail = obj.optString("detail").trim()
            if (time.isEmpty() || title.isEmpty()) null
            else AiPlanSlot(time = time, title = title, detail = detail)
        }
        if (slots.isEmpty()) {
            throw IllegalStateException("AI planner did not produce any schedule slots.")
        }
        return GeneratedDayPlan(summary = summary, slots = slots)
    }
}
