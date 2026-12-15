package com.group6.fitbite.data

import org.junit.Assert.assertEquals
import org.junit.Test

class NutritionMathTest {
    @Test fun portionUsesPerHundredGramRule() {
        assertEquals(139, NutritionMath.forPortion(116.0, 120))
        assertEquals(174, NutritionMath.forPortion(116.0, 150))
    }

    @Test fun actualPortionChangesTotalWithoutMutatingPlanValue() {
        val plan = listOf(FoodEntry("rice", 150), FoodEntry("chicken", 100))
        val actual = listOf(FoodEntry("rice", 120), FoodEntry("chicken", 100))
        val per100 = mapOf("rice" to 116.0, "chicken" to 165.0)
        val plannedKcal = NutritionMath.total(plan) { per100.getValue(it.foodId) }
        val actualKcal = NutritionMath.total(actual) { per100.getValue(it.foodId) }
        assertEquals(339, plannedKcal)
        assertEquals(304, actualKcal)
        assertEquals(150, plan.first().grams)
        assertEquals(120, actual.first().grams)
    }

    @Test fun blankOrNegativePortionDoesNotAddEnergy() {
        assertEquals(0, NutritionMath.forPortion(116.0, 0))
        assertEquals(0, NutritionMath.forPortion(116.0, -12))
    }
}
