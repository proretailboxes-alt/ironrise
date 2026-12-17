package com.example.data

import com.example.data.model.FoodPreference

data class PakistaniFoodItem(
    val id: String,
    val name: String,
    val portionUnit: String,
    val calories: Int,
    val proteinGrams: Int,
    val carbsGrams: Int,
    val fatGrams: Int,
    val isVegetarian: Boolean = true,
    val isVegan: Boolean = false
)

data class PlannedMealOption(
    val id: String,
    val mealType: String,
    val title: String,
    val portionDescription: String,
    val calories: Int,
    val proteinGrams: Int,
    val carbsGrams: Int,
    val fatGrams: Int
)

object NutritionCatalog {

    val pakistaniFoods: List<PakistaniFoodItem> = listOf(
        PakistaniFoodItem(
            id = "food_roti",
            name = "Whole Wheat Roti",
            portionUnit = "1 medium roti (35g)",
            calories = 105,
            proteinGrams = 3,
            carbsGrams = 21,
            fatGrams = 1,
            isVegetarian = true,
            isVegan = true
        ),
        PakistaniFoodItem(
            id = "food_daal",
            name = "Daal (Masoor / Moong)",
            portionUnit = "1 bowl (200g cooked)",
            calories = 195,
            proteinGrams = 12,
            carbsGrams = 30,
            fatGrams = 3,
            isVegetarian = true,
            isVegan = true
        ),
        PakistaniFoodItem(
            id = "food_chawal",
            name = "Boiled Chawal (Basmati)",
            portionUnit = "1 cup (150g cooked)",
            calories = 195,
            proteinGrams = 4,
            carbsGrams = 43,
            fatGrams = 1,
            isVegetarian = true,
            isVegan = true
        ),
        PakistaniFoodItem(
            id = "food_chicken",
            name = "Tawa / Light-Oil Chicken",
            portionUnit = "120g cooked portion",
            calories = 210,
            proteinGrams = 32,
            carbsGrams = 3,
            fatGrams = 7,
            isVegetarian = false,
            isVegan = false
        ),
        PakistaniFoodItem(
            id = "food_eggs",
            name = "Eggs (Boiled / Omelette)",
            portionUnit = "2 whole eggs",
            calories = 155,
            proteinGrams = 13,
            carbsGrams = 1,
            fatGrams = 11,
            isVegetarian = true,
            isVegan = false
        ),
        PakistaniFoodItem(
            id = "food_dahi",
            name = "Dahi (Plain Yogurt)",
            portionUnit = "1 cup (150g)",
            calories = 95,
            proteinGrams = 5,
            carbsGrams = 7,
            fatGrams = 5,
            isVegetarian = true,
            isVegan = false
        ),
        PakistaniFoodItem(
            id = "food_sabzi",
            name = "Seasonal Sabzi (Bhindi / Lauki)",
            portionUnit = "1 bowl (150g)",
            calories = 115,
            proteinGrams = 3,
            carbsGrams = 12,
            fatGrams = 6,
            isVegetarian = true,
            isVegan = true
        ),
        PakistaniFoodItem(
            id = "food_fruit",
            name = "Seasonal Fruit (Guava / Banana / Apple)",
            portionUnit = "1 medium piece",
            calories = 90,
            proteinGrams = 1,
            carbsGrams = 22,
            fatGrams = 0,
            isVegetarian = true,
            isVegan = true
        ),
        PakistaniFoodItem(
            id = "food_chana",
            name = "Roasted Kala Chana",
            portionUnit = "1 handful (35g)",
            calories = 130,
            proteinGrams = 7,
            carbsGrams = 21,
            fatGrams = 2,
            isVegetarian = true,
            isVegan = true
        )
    )

    fun mealPlanOptionsBySlot(preference: FoodPreference): Map<String, List<PlannedMealOption>> {
        val breakfast = when (preference) {
            FoodPreference.VEGAN -> listOf(
                PlannedMealOption("bf_v1", "Breakfast", "Moong Daal Chilla & Sabzi", "2 small chillas + 1/2 bowl sabzi + 1 fruit", 360, 16, 54, 7),
                PlannedMealOption("bf_v2", "Breakfast", "Roti & Kala Chana Bowl", "1.5 roti + 1/2 bowl chana + 1 banana", 390, 14, 70, 5),
                PlannedMealOption("bf_v3", "Breakfast", "Daliya (Wheat Porridge) & Fruit", "1 bowl oats/daliya + 1 apple + roasted chana", 350, 11, 64, 5)
            )
            FoodPreference.VEGETARIAN -> listOf(
                PlannedMealOption("bf_vg1", "Breakfast", "2 Boiled Eggs, 1 Roti & Dahi", "2 eggs + 1 medium roti + 1/2 cup dahi", 310, 19, 26, 14),
                PlannedMealOption("bf_vg2", "Breakfast", "Besan Chilla & Dahi Bowl", "2 besan chillas + 1 cup plain dahi", 340, 16, 38, 12),
                PlannedMealOption("bf_vg3", "Breakfast", "Egg Bhurji & 1 Roti", "2-egg light-oil bhurji + 1 medium roti + 1 guava", 350, 17, 44, 12)
            )
            FoodPreference.LOW_CARB -> listOf(
                PlannedMealOption("bf_lc1", "Breakfast", "3-Egg Sabzi Omelette & Dahi", "3 eggs + spinach/tomato sabzi + 1 cup dahi", 345, 25, 11, 22),
                PlannedMealOption("bf_lc2", "Breakfast", "2 Boiled Eggs & Tawa Chicken", "2 eggs + 60g tawa chicken + cucumber salad", 265, 29, 3, 15),
                PlannedMealOption("bf_lc3", "Breakfast", "Egg Bhurji & Half Roti", "3 eggs + 1/2 roti + 1/2 cup dahi", 335, 23, 15, 20)
            )
            else -> listOf(
                PlannedMealOption("bf_1", "Breakfast", "2 Boiled Eggs, 1 Roti & Fruit", "2 eggs + 1 medium roti + 1 medium guava/apple", 350, 17, 44, 12),
                PlannedMealOption("bf_2", "Breakfast", "Egg Omelette, 1 Roti & Dahi", "2-egg omelette + 1 roti + 1/2 cup plain dahi", 310, 19, 26, 14),
                PlannedMealOption("bf_3", "Breakfast", "Oats / Daliya & 2 Eggs", "1 bowl daliya + 2 boiled eggs", 365, 18, 42, 13)
            )
        }

        val lunch = when (preference) {
            FoodPreference.VEGAN -> listOf(
                PlannedMealOption("ln_v1", "Lunch", "Daal Chawal & Sabzi", "1 bowl daal + 1 cup chawal + 1 bowl sabzi", 505, 19, 85, 10),
                PlannedMealOption("ln_v2", "Lunch", "Daal, 2 Roti & Salad", "1 bowl masoor daal + 2 medium roti + kachumber", 425, 18, 76, 5),
                PlannedMealOption("ln_v3", "Lunch", "Chana Masala & 2 Roti", "1 bowl chana + 2 medium roti + 1 bowl sabzi", 510, 20, 84, 9)
            )
            FoodPreference.VEGETARIAN -> listOf(
                PlannedMealOption("ln_vg1", "Lunch", "Daal, 2 Roti, Dahi & Sabzi", "1 bowl daal + 2 roti + 1 cup dahi + 1 bowl sabzi", 615, 26, 91, 16),
                PlannedMealOption("ln_vg2", "Lunch", "Daal Chawal & Dahi Raita", "1 bowl daal + 1 cup chawal + 1 cup dahi", 485, 21, 80, 9),
                PlannedMealOption("ln_vg3", "Lunch", "Egg Curry, 2 Roti & Salad", "2 eggs in curry + 2 roti + 1/2 cup dahi", 495, 23, 52, 19)
            )
            FoodPreference.LOW_CARB -> listOf(
                PlannedMealOption("ln_lc1", "Lunch", "Tawa Chicken, Sabzi & Dahi", "180g tawa chicken + 1 bowl sabzi + 1 cup dahi", 525, 56, 23, 21),
                PlannedMealOption("ln_lc2", "Lunch", "Chicken Seekh / Boti & 1 Roti", "150g chicken + 1 medium roti + 1 cup raita", 460, 48, 30, 15),
                PlannedMealOption("ln_lc3", "Lunch", "2 Eggs, Chicken & Sabzi Bowl", "120g chicken + 2 boiled eggs + 1 bowl sabzi", 480, 48, 16, 24)
            )
            else -> listOf(
                PlannedMealOption("ln_1", "Lunch", "Chicken, 1.5 Roti, Daal & Dahi", "120g tawa chicken + 1.5 roti + 1/2 bowl daal + 1 cup dahi", 560, 48, 56, 15),
                PlannedMealOption("ln_2", "Lunch", "Chicken & Chawal + Raita", "150g chicken curry + 1 cup boiled chawal + 1 cup dahi", 550, 49, 53, 14),
                PlannedMealOption("ln_3", "Lunch", "Daal, 2 Roti, 1 Egg & Salad", "1 bowl daal + 2 roti + 1 boiled egg + kachumber", 485, 24, 73, 11)
            )
        }

        val dinner = when (preference) {
            FoodPreference.VEGAN -> listOf(
                PlannedMealOption("dn_v1", "Dinner", "Sabzi, 2 Roti & Daal", "1 bowl sabzi + 2 medium roti + 1/2 bowl daal", 420, 15, 69, 9),
                PlannedMealOption("dn_v2", "Dinner", "Daal Chawal & Kachumber", "1.5 bowls daal + 1 cup chawal + fresh salad", 490, 22, 88, 5),
                PlannedMealOption("dn_v3", "Dinner", "Aloo Palak Sabzi & 2 Roti", "1.5 bowls sabzi + 2 medium roti", 385, 11, 60, 11)
            )
            FoodPreference.VEGETARIAN -> listOf(
                PlannedMealOption("dn_vg1", "Dinner", "Sabzi, 2 Roti & Dahi", "1 bowl seasonal sabzi + 2 roti + 1 cup dahi", 420, 14, 61, 13),
                PlannedMealOption("dn_vg2", "Dinner", "Daal, 1.5 Roti & 1 Boiled Egg", "1 bowl daal + 1.5 roti + 1 egg", 430, 23, 62, 10),
                PlannedMealOption("dn_vg3", "Dinner", "Daal Chawal & Dahi", "1 bowl daal + 1 cup chawal + 1 cup dahi", 485, 21, 80, 9)
            )
            FoodPreference.LOW_CARB -> listOf(
                PlannedMealOption("dn_lc1", "Dinner", "Light Chicken Karahi & Sabzi", "160g chicken + 1 bowl bhindi/lauki sabzi + 1/2 roti", 445, 47, 25, 16),
                PlannedMealOption("dn_lc2", "Dinner", "Chicken Tikka & Raita", "180g grilled chicken + 1 cup dahi raita + salad", 410, 53, 12, 16),
                PlannedMealOption("dn_lc3", "Dinner", "Omelette & Sabzi Plate", "3-egg omelette + 1 bowl sabzi + 1/2 cup dahi", 400, 25, 17, 25)
            )
            else -> listOf(
                PlannedMealOption("dn_1", "Dinner", "Light Chicken, Sabzi & 1 Roti", "120g chicken + 1 bowl sabzi + 1 medium roti", 430, 38, 36, 14),
                PlannedMealOption("dn_2", "Dinner", "Daal, 1.5 Roti & Dahi", "1 bowl daal + 1.5 roti + 1 cup dahi", 445, 22, 69, 9),
                PlannedMealOption("dn_3", "Dinner", "Chicken Boti, 1 Roti & Raita", "150g tawa chicken + 1 roti + 1 cup dahi raita", 460, 48, 30, 14)
            )
        }

        val snack = when (preference) {
            FoodPreference.LOW_CARB -> listOf(
                PlannedMealOption("sn_lc1", "Snack", "1 Cup Dahi & Cucumber", "1 cup plain dahi + sliced cucumber", 115, 6, 9, 5),
                PlannedMealOption("sn_lc2", "Snack", "2 Boiled Eggs & Black Tea", "2 boiled eggs + unsweetened chai", 155, 13, 1, 11),
                PlannedMealOption("sn_lc3", "Snack", "1 Guava & Roasted Chana", "1 medium guava + 20g roasted chana", 155, 5, 31, 2)
            )
            FoodPreference.VEGAN -> listOf(
                PlannedMealOption("sn_v1", "Snack", "Seasonal Fruit & Roasted Chana", "1 medium banana/guava + 35g roasted chana", 220, 8, 43, 2),
                PlannedMealOption("sn_v2", "Snack", "2 Seasonal Fruits", "1 apple + 1 guava", 170, 2, 42, 0),
                PlannedMealOption("sn_v3", "Snack", "Roasted Chana & Chai", "40g roasted chana + black tea", 150, 8, 24, 2)
            )
            else -> listOf(
                PlannedMealOption("sn_1", "Snack", "1 Cup Dahi & Seasonal Fruit", "1 cup plain dahi + 1 medium banana/guava", 185, 6, 29, 5),
                PlannedMealOption("sn_2", "Snack", "Roasted Chana & 1 Fruit", "35g roasted chana + 1 apple/guava", 220, 8, 43, 2),
                PlannedMealOption("sn_3", "Snack", "2 Boiled Eggs & 1 Fruit", "2 boiled eggs + 1 medium guava", 245, 14, 23, 11)
            )
        }

        return mapOf(
            "Breakfast" to breakfast,
            "Lunch" to lunch,
            "Dinner" to dinner,
            "Snack" to snack
        )
    }
}
