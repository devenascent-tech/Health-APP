package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

enum class DietPreference(val key: String, val label: String) {
    VEGETARIAN("Vegetarian", "Vegetarian"),
    EGGETARIAN("Eggetarian", "Eggetarian"),
    NON_VEG("Non-Veg", "Non-Veg");

    companion object {
        fun fromKey(raw: String?): DietPreference =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: VEGETARIAN
    }
}

enum class FitnessGoal(val key: String, val label: String, val profileLabel: String) {
    LOSE("lose", "Lose Weight", "Fat Loss"),
    GAIN("gain", "Gain Weight", "Gain Weight"),
    MUSCLE("muscle", "Build Muscle", "Muscle Gain"),
    MAINTAIN("maintain", "Maintain", "Maintain & Tone");

    companion object {
        fun fromKey(raw: String?): FitnessGoal =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: MUSCLE
    }
}

enum class ExerciseLevel(
    val key: String,
    val label: String,
    val meta: String,
    val summary: String,
    val activityMultiplier: Double
) {
    MILD(
        key = "Mild",
        label = "Mild",
        meta = "15 min · 95 kcal",
        summary = "Gentle 10-min joint mobility warm-up + 5-min relaxed breathing walk.",
        activityMultiplier = 1.25
    ),
    MODERATE(
        key = "Moderate",
        label = "Moderate",
        meta = "25 min · 180 kcal",
        summary = "Brisk 15-min walk + 10-min Surya Namaskar & bodyweight lunges.",
        activityMultiplier = 1.40
    ),
    INTENSE(
        key = "Intense",
        label = "Intense",
        meta = "40 min · 320 kcal",
        summary = "20-min interval run + 20-min push-ups, squats, and core circuit.",
        activityMultiplier = 1.60
    );

    companion object {
        fun fromKey(raw: String?): ExerciseLevel =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: MODERATE
    }
}

enum class ChallengeStatus(val key: String, val badgeLabel: String) {
    DUE("due", "Due now"),
    COMPLETED("completed", "Completed"),
    DELAYED("delayed", "Delayed 10m"),
    SKIPPED("skipped", "Skipped");

    companion object {
        fun fromKey(raw: String?): ChallengeStatus =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: DUE
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Rohan Nair",
    val age: Int = 29,
    val sex: String = "Male",
    val heightCm: Double = 174.0,
    val weightKg: Double = 68.5,
    val waistCm: Double = 84.0,
    val hipsCm: Double = 96.0,
    val chestCm: Double = 98.0,
    val dietPreference: String = DietPreference.VEGETARIAN.key,
    val goal: String = FitnessGoal.MUSCLE.key,
    val purchasedSupplement: String = "Plant / Whey Protein",
    val exerciseLevel: String = ExerciseLevel.MODERATE.key,
    val allergies: List<String> = listOf("Peanuts"),
    val medicalFlag: Boolean = false,
    val alarmTime: String = "6:30 AM",
    val wakeTime: String = "6:30 AM",
    val sleepTime: String = "10:30 PM",
    val goesToGym: Boolean = false,
    val gymFocus: String = "Full Body Conditioning",
    val notificationsEnabled: Boolean = true,
    val onboardingDone: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val safeModeActive: Boolean
        get() = age < 18 || medicalFlag
}

@Keep
@IgnoreExtraProperties
data class SpecialistProfile(
    @DocumentId val id: String = "",
    val name: String = "",
    val role: String = "trainer",
    val specialty: String = "",
    val experienceYears: Int = 3,
    val certification: String = "",
    val monthlyFee: String = "₹2,499/mo",
    val availability: String = "Mon–Sat · 6 AM – 9 PM",
    val bio: String = "",
    val active: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CoachAssignmentRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val specialistId: String = "",
    val specialistName: String = "",
    val specialistRole: String = "trainer",
    val notes: String = "",
    val status: String = "requested",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class GymExercise(
    val name: String,
    val setsReps: String,
    val rest: String
)

@Keep
@IgnoreExtraProperties
data class MeasurementLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateLabel: String = "",
    val weightKg: Double = 0.0,
    val waistCm: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChallengeLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val dateLabel: String = "",
    val exerciseLevel: String = ExerciseLevel.MODERATE.key,
    val alarmTimeLabel: String = "6:30 AM",
    val status: String = ChallengeStatus.DUE.key,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PurchasedSupplement(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productId: String = "",
    val name: String = "",
    val priceDisplay: String = "",
    val channel: String = "in_app",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiPlanSlot(
    val time: String = "",
    val title: String = "",
    val detail: String = ""
)

@Keep
@IgnoreExtraProperties
data class AiDayPlan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val summary: String = "",
    val slots: List<AiPlanSlot> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class SupplementProduct(
    val id: String,
    val name: String,
    val goal: String,
    val tag: String,
    val description: String,
    val priceDisplay: String,
    val servingsLabel: String
)

data class StackRecommendation(
    val productId: String,
    val title: String,
    val reason: String,
    val priceMeta: String,
    val priceOnly: String
)

data class MealEntry(
    val mealType: String,
    val timeLabel: String,
    val description: String,
    val kcalLabel: String
)

data class HealthMetrics(
    val bmi: Double,
    val bmiLabel: String,
    val bmiStatus: MetricLevel,
    val whtr: Double,
    val whtrFlag: String,
    val whtrElevated: Boolean,
    val targetKcal: Int,
    val targetProteinGrams: Int
)

enum class MetricLevel {
    NORMAL,
    WARNING,
    ERROR
}

data class ScheduleDayItem(
    val dayShort: String,
    val dayNumber: String,
    val dateKey: String,
    val isToday: Boolean
)

object DinacharyaCatalog {
    const val WEB_STORE_URL = "https://dinacharya.in/store"

    val ownedSupplementOptions = listOf(
        "Plant / Whey Protein" to "Whey / Plant Protein",
        "Mass Gainer" to "Mass Gainer",
        "L-Carnitine" to "L-Carnitine Burn",
        "Creatine" to "Creatine",
        "None" to "None yet"
    )

    val gymFocusOptions = listOf(
        "Full Body Conditioning",
        "Push / Pull / Legs",
        "Strength & Hypertrophy",
        "Fat Loss & Cardio Mix"
    )

    val allProducts = listOf(
        SupplementProduct(
            id = "whey_isolate",
            name = "Whey Isolate Unflavoured",
            goal = "muscle",
            tag = "Build Muscle",
            description = "27 g protein per scoop · Fast recovery · 30 servings",
            priceDisplay = "₹1,699",
            servingsLabel = "30 servings"
        ),
        SupplementProduct(
            id = "plant_protein",
            name = "Plant Protein Isolate",
            goal = "muscle",
            tag = "Build Muscle",
            description = "24 g pea & brown rice protein · Vegan · 30 servings",
            priceDisplay = "₹1,299",
            servingsLabel = "30 servings"
        ),
        SupplementProduct(
            id = "creatine_mono",
            name = "Creatine Monohydrate",
            goal = "muscle",
            tag = "Build Muscle",
            description = "3 g micronized creatine per serving · 60 servings",
            priceDisplay = "₹799",
            servingsLabel = "60 servings"
        ),
        SupplementProduct(
            id = "l_carnitine",
            name = "L-Carnitine + Green Tea",
            goal = "lose",
            tag = "Lose Weight",
            description = "Supports fat metabolism & morning energy · 30 servings",
            priceDisplay = "₹899",
            servingsLabel = "30 servings"
        ),
        SupplementProduct(
            id = "acv_fibre",
            name = "Apple Cider & Fibre Complex",
            goal = "lose",
            tag = "Lose Weight",
            description = "Satiety & gut balance before meals · 45 servings",
            priceDisplay = "₹649",
            servingsLabel = "45 servings"
        ),
        SupplementProduct(
            id = "clean_mass_gainer",
            name = "Clean Mass Gainer",
            goal = "gain",
            tag = "Gain Weight",
            description = "450 clean kcal + 22 g protein per shake · 20 servings",
            priceDisplay = "₹1,499",
            servingsLabel = "20 servings"
        ),
        SupplementProduct(
            id = "omega3_d3",
            name = "Omega-3 + Vitamin D3",
            goal = "all",
            tag = "Daily Recovery",
            description = "Joint support & inflammation control · 60 softgels",
            priceDisplay = "₹599",
            servingsLabel = "60 softgels"
        ),
        SupplementProduct(
            id = "ashwagandha_ksm66",
            name = "Ashwagandha KSM-66",
            goal = "all",
            tag = "Daily Recovery",
            description = "Restorative sleep & stress balance · 60 capsules",
            priceDisplay = "₹499",
            servingsLabel = "60 capsules"
        )
    )

    fun recommendationFor(goal: String, owned: String): StackRecommendation = when (FitnessGoal.fromKey(goal)) {
        FitnessGoal.LOSE -> StackRecommendation(
            productId = "l_carnitine",
            title = "L-Carnitine + Green Tea Extract",
            reason = "Supports fat metabolism alongside your calorie deficit and morning cardio.",
            priceMeta = "₹899 · 30 servings",
            priceOnly = "₹899"
        )
        FitnessGoal.GAIN -> StackRecommendation(
            productId = "clean_mass_gainer",
            title = "Clean Mass Gainer + Digestive Enzymes",
            reason = "Adds 450 clean kcal per shake to help you hit your daily surplus comfortably.",
            priceMeta = "₹1,499 · 20 servings",
            priceOnly = "₹1,499"
        )
        FitnessGoal.MUSCLE, FitnessGoal.MAINTAIN -> {
            if (owned.contains("Creatine", ignoreCase = true)) {
                StackRecommendation(
                    productId = "omega3_d3",
                    title = "Omega-3 + Vitamin D3",
                    reason = "Complements your Creatine intake with joint recovery and daily micronutrient balance.",
                    priceMeta = "₹599 · 60 softgels",
                    priceOnly = "₹599"
                )
            } else {
                StackRecommendation(
                    productId = "creatine_mono",
                    title = "Creatine Monohydrate (3 g/day)",
                    reason = "Pairs with your protein intake to boost strength output and lean muscle recovery.",
                    priceMeta = "₹799 · 60 servings",
                    priceOnly = "₹799"
                )
            }
        }
    }

    fun sampleMealsFor(diet: DietPreference): List<MealEntry> = when (diet) {
        DietPreference.VEGETARIAN -> listOf(
            MealEntry("Breakfast", "8:15 AM", "Vegetable Poha + Roasted Chana", "420 kcal"),
            MealEntry("Lunch", "1:15 PM", "2 Phulkas, Moong Dal, Curd & Salad", "740 kcal"),
            MealEntry("Dinner", "8:30 PM", "Paneer Bhurji + 1 Jowar Bhakri", "760 kcal")
        )
        DietPreference.EGGETARIAN -> listOf(
            MealEntry("Breakfast", "8:15 AM", "2 Boiled Eggs + 2 Multigrain Toast", "440 kcal"),
            MealEntry("Lunch", "1:15 PM", "2 Phulkas, Rajma & Kachumber", "720 kcal"),
            MealEntry("Dinner", "8:30 PM", "Egg Bhurji + 150 g Brown Rice", "760 kcal")
        )
        DietPreference.NON_VEG -> listOf(
            MealEntry("Breakfast", "8:15 AM", "Oats Upma + 2 Egg Whites", "410 kcal"),
            MealEntry("Lunch", "1:15 PM", "Grilled Tandoori Chicken + 2 Phulkas", "760 kcal"),
            MealEntry("Dinner", "8:30 PM", "Fish Curry + Steamed Rice & Greens", "750 kcal")
        )
    }

    fun calculateHealthMetrics(profile: UserProfile): HealthMetrics {
        val heightMeters = (profile.heightCm / 100.0).coerceAtLeast(0.8)
        val bmi = profile.weightKg / (heightMeters * heightMeters)
        val whtr = profile.waistCm / profile.heightCm.coerceAtLeast(80.0)

        // Asian Indian BMI cut-offs
        val (bmiLabel, bmiStatus) = when {
            bmi < 18.5 -> "Underweight" to MetricLevel.WARNING
            bmi < 23.0 -> "Normal" to MetricLevel.NORMAL
            bmi < 25.0 -> "Overweight" to MetricLevel.WARNING
            else -> "Obese" to MetricLevel.ERROR
        }

        val whtrElevated = whtr >= 0.50
        val whtrFlag = if (whtrElevated) "Elevated (≥ 0.50)" else "Healthy (< 0.50)"

        // Mifflin-St Jeor BMR
        val baseBmr = 10.0 * profile.weightKg + 6.25 * profile.heightCm - 5.0 * profile.age +
            if (profile.sex.equals("Female", ignoreCase = true)) -161.0 else 5.0
        val activity = ExerciseLevel.fromKey(profile.exerciseLevel).activityMultiplier
        val tdee = baseBmr * activity
        val goalAdjust = when (FitnessGoal.fromKey(profile.goal)) {
            FitnessGoal.LOSE -> -350.0
            FitnessGoal.GAIN -> 350.0
            FitnessGoal.MUSCLE -> 150.0
            FitnessGoal.MAINTAIN -> 0.0
        }
        val targetKcal = ((tdee + goalAdjust).coerceIn(1200.0, 4000.0) / 10.0).roundToInt() * 10
        val proteinFactor = when (FitnessGoal.fromKey(profile.goal)) {
            FitnessGoal.MUSCLE -> 1.5
            FitnessGoal.LOSE -> 1.4
            FitnessGoal.GAIN -> 1.35
            FitnessGoal.MAINTAIN -> 1.3
        }
        val targetProtein = (profile.weightKg * proteinFactor).roundToInt().coerceIn(45, 220)

        return HealthMetrics(
            bmi = bmi,
            bmiLabel = bmiLabel,
            bmiStatus = bmiStatus,
            whtr = whtr,
            whtrFlag = whtrFlag,
            whtrElevated = whtrElevated,
            targetKcal = targetKcal,
            targetProteinGrams = targetProtein
        )
    }

    fun formatIndianNumber(value: Int): String =
        NumberFormat.getIntegerInstance(Locale("en", "IN")).format(value)

    fun todayDateKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun todayDateLabel(): String =
        SimpleDateFormat("d MMM yyyy", Locale.US).format(Date())

    fun gymPlanFor(goal: FitnessGoal, level: ExerciseLevel, focus: String): List<GymExercise> {
        val sets = when (level) {
            ExerciseLevel.MILD -> "2 sets"
            ExerciseLevel.MODERATE -> "3 sets"
            ExerciseLevel.INTENSE -> "4 sets"
        }
        val rest = when (level) {
            ExerciseLevel.MILD -> "60s rest"
            ExerciseLevel.MODERATE -> "75s rest"
            ExerciseLevel.INTENSE -> "90s rest"
        }
        return when {
            focus.contains("Push", ignoreCase = true) -> listOf(
                GymExercise("Incline Dumbbell Press", "$sets × 10–12 reps", rest),
                GymExercise("Seated Cable Row", "$sets × 10–12 reps", rest),
                GymExercise("Barbell Back Squat", "$sets × 8–10 reps", rest),
                GymExercise("Overhead Shoulder Press", "$sets × 10 reps", "60s rest")
            )
            focus.contains("Fat Loss", ignoreCase = true) || goal == FitnessGoal.LOSE -> listOf(
                GymExercise("Treadmill Incline Walk / Intervals", if (level == ExerciseLevel.INTENSE) "18 min intervals" else "15 min brisk", "Continuous"),
                GymExercise("Goblet Squat to Press", "$sets × 12 reps", "45s rest"),
                GymExercise("Lat Pulldown", "$sets × 12 reps", "45s rest"),
                GymExercise("Cable Woodchoppers & Plank", "$sets × 45 sec", "45s rest")
            )
            focus.contains("Strength", ignoreCase = true) || goal == FitnessGoal.MUSCLE -> listOf(
                GymExercise("Barbell Bench Press", "$sets × 6–8 reps", rest),
                GymExercise("Romanian Deadlift", "$sets × 8–10 reps", rest),
                GymExercise("Assisted Pull-Ups / Lat Pulldown", "$sets × 8–10 reps", rest),
                GymExercise("Dumbbell Walking Lunges", "$sets × 10 / leg", "60s rest")
            )
            else -> listOf(
                GymExercise("Leg Press", "$sets × 12 reps", rest),
                GymExercise("Dumbbell Chest Press", "$sets × 10–12 reps", rest),
                GymExercise("Seated Cable Row", "$sets × 12 reps", rest),
                GymExercise("Hanging Knee Raises / Plank", "$sets × 40 sec", "45s rest")
            )
        }
    }

    fun parseTimeMinutes(label: String, defaultMinutes: Int = 6 * 60 + 30): Int {
        val cleaned = label.trim().uppercase(Locale.US)
        val match = Regex("^(\\d{1,2}):(\\d{2})\\s*(AM|PM)$").find(cleaned) ?: return defaultMinutes
        val rawHour = match.groupValues[1].toIntOrNull() ?: return defaultMinutes
        val minute = match.groupValues[2].toIntOrNull() ?: return defaultMinutes
        val period = match.groupValues[3]
        if (rawHour !in 1..12 || minute !in 0..59) return defaultMinutes
        val hour24 = when {
            period == "AM" && rawHour == 12 -> 0
            period == "PM" && rawHour != 12 -> rawHour + 12
            else -> rawHour
        }
        return hour24 * 60 + minute
    }

    fun formatTime12Hour(hour24: Int, minute: Int): String {
        val safeHour = ((hour24 % 24) + 24) % 24
        val safeMin = minute.coerceIn(0, 59)
        val period = if (safeHour < 12) "AM" else "PM"
        val hour12 = when {
            safeHour == 0 -> 12
            safeHour > 12 -> safeHour - 12
            else -> safeHour
        }
        return String.format(Locale.US, "%d:%02d %s", hour12, safeMin, period)
    }

    fun addMinutesToTimeLabel(label: String, deltaMinutes: Int): String {
        val base = parseTimeMinutes(label)
        val total = (base + deltaMinutes + 24 * 60) % (24 * 60)
        return formatTime12Hour(total / 60, total % 60)
    }

    fun nextSevenDays(): List<ScheduleDayItem> {
        val cal = Calendar.getInstance()
        val dayFmt = SimpleDateFormat("EEE", Locale.US)
        val numFmt = SimpleDateFormat("dd", Locale.US)
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return (0 until 7).map { offset ->
            val date = cal.time
            val item = ScheduleDayItem(
                dayShort = dayFmt.format(date),
                dayNumber = numFmt.format(date),
                dateKey = keyFmt.format(date),
                isToday = offset == 0
            )
            cal.add(Calendar.DAY_OF_YEAR, 1)
            item
        }
    }
}
