package com.mealscore.dto;

import com.mealscore.dto.MealDtos.MealSummary;
import com.mealscore.entity.MealCategory;

import java.time.LocalDate;
import java.util.List;

public final class AdminDtos {

    private AdminDtos() {
    }

    /** Autocomplete suggestion from the Turkish meal catalog. */
    public record CatalogSuggestion(Long id, String name, MealCategory category, Integer calories) {
    }

    /** Result from TheMealDB converted to our own format (category is our best guess). */
    public record ExternalMeal(
            String externalId,
            String name,
            MealCategory category,
            String originalCategory,
            String area,
            String imageUrl,
            String description) {
    }

    public record Totals(long users, long meals, long activeMeals, long menus, long ratings, long comments) {
    }

    public record WeeklyAverage(LocalDate weekStart, Double average, long count) {
    }

    public record CategoryStat(MealCategory category, Double average, long count) {
    }

    public record Stats(
            Totals totals,
            List<WeeklyAverage> weeklyAverages,
            List<CategoryStat> categories,
            List<MealSummary> topMeals,
            List<MealSummary> worstMeals) {
    }
}
