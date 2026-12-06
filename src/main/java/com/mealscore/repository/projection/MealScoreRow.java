package com.mealscore.repository.projection;

/** Average score and rating count of one meal (all days). */
public record MealScoreRow(Long mealId, Double average, Long count) {
}
