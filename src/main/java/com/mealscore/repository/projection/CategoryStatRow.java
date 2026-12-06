package com.mealscore.repository.projection;

import com.mealscore.entity.MealCategory;

public record CategoryStatRow(MealCategory category, Long count, Double average) {
}
