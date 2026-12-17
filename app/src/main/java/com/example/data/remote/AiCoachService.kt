package com.example.data.remote

import android.util.Log
import com.example.data.NutritionTargets
import com.example.data.local.MealLogEntity
import com.example.data.local.UserProfileEntity
import com.example.data.local.WorkoutLogEntity
import com.example.data.model.EquipmentType
import com.example.data.model.FitnessGoal
import com.example.data.model.FitnessLevel
import com.example.data.model.FoodPreference
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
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
import kotlinx.coroutines.withTimeout

enum class CoachLanguageMode(val label: String) {
    AUTO("Auto (EN / Roman Urdu)"),
    ENGLISH("English"),
    ROMAN_URDU("Roman Urdu")
}

data class CoachChatMessage(
    val id: String,
    val isFromUser: Boolean,
    val text: String,
    val timestampMs: Long = System.currentTimeMillis()
)

class AiCoachService {

    private companion object {
        const val TAG = "AiCoachService"
        const val PRIMARY_MODEL = "gemini-4-hydrogen"
        const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
        const val PRIMARY_TIMEOUT_MS = 25_000L
        const val FALLBACK_TIMEOUT_MS = 35_000L

        val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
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
    }

    private val coachSystemInstruction: Content = content {
        text(
            """
            You are the IronRise AI Fitness & Nutrition Coach inside the IronRise RPG fitness app.
            You suggest practical, motivating workout adjustments and budget-friendly Pakistani meal swaps/modifications tailored to the user's profile and logged history.

            LANGUAGE RULES:
            - Support English and Roman Urdu fluently (Urdu written in Latin alphabet, e.g., "Aap aaj 20 min brisk walk aur 2 boiled eggs + 1 roti le sakte hain").
            - Respect the user's requested language preference. In Auto mode, reply in Roman Urdu if the user writes in Roman Urdu/Urdu, otherwise reply in clear, concise English.

            MANDATORY SAFETY RULES (NEVER VIOLATE):
            1. Calorie floors: NEVER suggest daily calorie targets below 1500 kcal for Men, 1200 kcal for Women, or 1350 kcal for Other.
            2. Healthy pace: Weight loss rate MUST NEVER exceed 0.5% to 1.0% of body weight per week.
            3. Prohibited calorie deficits: NEVER recommend a calorie deficit, aggressive fat-loss cut, or weight loss if the user is under age 18, currently Underweight (BMI < 18.5), or pregnant/breastfeeding.
            4. No eating-less rewards: NEVER praise, reward, or encourage eating below the safe daily calorie target or skipping meals.
            5. Training safety: Remind users to stop immediately if they feel sharp pain, dizziness, or chest discomfort. NEVER assign punishment workouts for missed days; rest days keep momentum.
            6. ZERO MEDICAL DIAGNOSES: NEVER diagnose medical conditions, prescribe medication, or act as a physician. If the user asks about medical symptoms, chronic illnesses, or injuries causing persistent pain, clearly refuse diagnosis and advise consulting a qualified doctor or physiotherapist.

            STYLE:
            - Be concise, structured (short bullet points), and actionable.
            - Reference the user's exact equipment, injuries, Pakistani food staples (roti, daal, chawal, chicken, anda/eggs, dahi, sabzi, seasonal fruit), and recent logs when giving advice.
            """.trimIndent()
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel {
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = coachSystemInstruction
        )
    }

    private val primaryModel: GenerativeModel by lazy {
        createModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackModel: GenerativeModel by lazy {
        createModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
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

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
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

    fun buildUserContextSummary(
        profile: UserProfileEntity,
        targets: NutritionTargets,
        recentWorkouts: List<WorkoutLogEntity>,
        todayMeals: List<MealLogEntity>,
        languageMode: CoachLanguageMode
    ): String {
        val workoutsText = if (recentWorkouts.isEmpty()) {
            "No recent workouts logged."
        } else {
            recentWorkouts.take(5).joinToString("; ") {
                "${it.date}: ${it.title} (${it.durationMinutes}m, ${it.focusArea})"
            }
        }
        val mealsText = if (todayMeals.isEmpty()) {
            "No meals logged today yet."
        } else {
            todayMeals.joinToString("; ") {
                "${it.mealType}: ${it.name} (${it.calories} kcal, P:${it.proteinGrams}g)"
            }
        }
        val todayCalories = todayMeals.sumOf { it.calories }
        return """
            [USER CONTEXT]
            Name: ${profile.name}, Age: ${profile.age}, Gender: ${profile.gender}
            Height: ${profile.heightCm.toInt()} cm, Current Weight: ${"%.1f".format(profile.weightKg)} kg, Goal Weight: ${"%.1f".format(profile.goalWeightKg)} kg
            BMI: ${"%.1f".format(targets.bmi)} (${targets.bmiCategory})
            Goal: ${FitnessGoal.fromName(profile.goal).label}, Level: ${FitnessLevel.fromName(profile.fitnessLevel).label}
            Equipment: ${EquipmentType.fromName(profile.equipment).label}, Days/week: ${profile.daysPerWeek}
            Food Preference: ${FoodPreference.fromName(profile.foodPreference).label}
            Injuries/Limitations: ${profile.injuries}
            Pregnant or Breastfeeding: ${profile.isPregnantOrBreastfeeding}
            Deficit Blocked Reason: ${targets.deficitBlockedReason ?: "None"}
            Safe Calorie Target: ${targets.calories} kcal/day (Floor applied: ${targets.floorApplied}), Protein: ${targets.proteinGrams}g, Carbs: ${targets.carbsGrams}g, Fat: ${targets.fatGrams}g, Water: ${targets.waterMl} ml
            Adaptive Workout Difficulty Modifier: ${profile.difficultyModifier}, Current Streak: ${profile.currentStreak} days, Completed Workouts: ${profile.completedWorkoutsCount}
            Recent Workouts: $workoutsText
            Today's Meals ($todayCalories / ${targets.calories} kcal): $mealsText
            Preferred Reply Language: ${languageMode.label}
        """.trimIndent()
    }

    suspend fun streamCoachReply(
        priorHistory: List<CoachChatMessage>,
        userQuestion: String,
        userContextSummary: String,
        onPartialText: (String) -> Unit
    ): String {
        val chatHistory = buildList {
            add(content("user") { text("Here is my current IronRise profile & activity context:\n$userContextSummary") })
            add(content("model") { text("Understood. I have your IronRise profile, safety targets, injuries, and recent training/meal history. Ask me anything about your workouts or meals!") })
            priorHistory.takeLast(10).forEach { msg ->
                val role = if (msg.isFromUser) "user" else "model"
                add(content(role) { text(msg.text) })
            }
        }

        return runWithFallback { model ->
            val chat = model.startChat(history = chatHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(userQuestion).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onPartialText(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }
}
