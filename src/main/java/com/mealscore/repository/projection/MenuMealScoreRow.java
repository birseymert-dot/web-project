package com.mealscore.repository.projection;

/** Dish score of a day: average of the ratings one meal received on one menu. */
public record MenuMealScoreRow(Long menuId, Long mealId, Double average, Long count) {
}
