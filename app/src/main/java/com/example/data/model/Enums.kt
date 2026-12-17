package com.example.data.model

enum class FitnessGoal(val label: String, val subtitle: String) {
    LOSE_FAT("Lose Fat", "Calorie deficit & high-output conditioning"),
    BUILD_MUSCLE("Build Muscle", "Progressive overload & protein surplus"),
    STAY_FIT("Stay Fit", "Balanced strength, stamina & consistency");

    companion object {
        fun fromName(name: String): FitnessGoal =
            entries.firstOrNull { it.name == name } ?: STAY_FIT
    }
}

enum class FitnessLevel(val label: String, val baseStat: Int) {
    BEGINNER("Beginner", 10),
    INTERMEDIATE("Intermediate", 18),
    ADVANCED("Advanced", 26);

    companion object {
        fun fromName(name: String): FitnessLevel =
            entries.firstOrNull { it.name == name } ?: BEGINNER
    }
}

enum class EquipmentType(val label: String) {
    NONE("None (Bodyweight)"),
    DUMBBELLS("Dumbbells"),
    GYM("Full Gym");

    companion object {
        fun fromName(name: String): EquipmentType =
            entries.firstOrNull { it.name == name } ?: NONE
    }
}

enum class FoodPreference(val label: String) {
    BALANCED("Balanced"),
    HIGH_PROTEIN("High Protein"),
    VEGETARIAN("Vegetarian"),
    VEGAN("Vegan"),
    LOW_CARB("Low Carb");

    companion object {
        fun fromName(name: String): FoodPreference =
            entries.firstOrNull { it.name == name } ?: BALANCED
    }
}

enum class RankTier(val label: String, val minLevel: Int) {
    ROOKIE("Rookie", 1),
    BRONZE("Bronze", 5),
    SILVER("Silver", 10),
    GOLD("Gold", 16),
    PLATINUM("Platinum", 23),
    LEGEND("Legend", 32);

    companion object {
        fun forLevel(level: Int): RankTier {
            var current = ROOKIE
            for (tier in entries) {
                if (level >= tier.minLevel) current = tier
            }
            return current
        }
    }
}

enum class QuestType(val title: String, val xpReward: Int) {
    WORKOUT("Complete Workout", 120),
    STEPS("Daily Steps", 80),
    WATER("Hydration Goal", 60),
    MEALS("Log Meals", 90)
}

enum class StatAttribute(val label: String, val description: String) {
    STRENGTH("Strength", "Grows from resistance workouts and workout quests"),
    STAMINA("Stamina", "Grows from endurance work, steps, and hydration"),
    AGILITY("Agility", "Grows from mobility, bodyweight circuits, and steps"),
    DISCIPLINE("Discipline", "Grows from streaks, logged meals, and full quest clears")
}

enum class ExerciseCategory(val label: String) {
    PUSH("Push"),
    PULL("Pull"),
    LEGS("Legs"),
    CORE("Core"),
    CARDIO("Cardio")
}

enum class WorkoutFeedback(val label: String) {
    TOO_HARD("Too Hard"),
    JUST_RIGHT("Just Right"),
    TOO_EASY("Too Easy")
}
