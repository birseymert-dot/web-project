package com.mealscore.dto;

import com.mealscore.dto.RatingDtos.MyRating;
import com.mealscore.entity.Allergen;
import com.mealscore.entity.MealCategory;
import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class MealDtos {

    private MealDtos() {
    }

    /** Data for a meal card (search, top/worst, admin list). score = all-time average of the meal. */
    public record MealSummary(
            Long id,
            String name,
            MealCategory category,
            Integer calories,
            String imageUrl,
            Set<Allergen> allergens,
            boolean active,
            ScoreDto score) {
    }

    public record MealDetail(
            Long id,
            String name,
            MealCategory category,
            Integer calories,
            String imageUrl,
            String description,
            Set<Allergen> allergens,
            boolean active,
            ScoreDto score,
            /* number of 5,4,3,2,1 star ratings, keys "5".."1" */
            Map<Integer, Long> distribution,
            /* days on which this meal is served (last 30 days and next 14 days), newest first */
            List<Serving> servings) {
    }

    /** One day on which the meal is on the menu. ratable = the day is today or in the past. */
    public record Serving(Long menuId, LocalDate date, boolean ratable, ScoreDto score, MyRating myRating) {
    }

    public record MealRequest(
            @NotBlank(message = "Name is required")
            @Size(max = 120, message = "Name can be at most 120 characters")
            String name,

            @NotNull(message = "Category is required")
            MealCategory category,

            @PositiveOrZero(message = "Calories cannot be negative")
            @Max(value = 5000, message = "Calories value is too large")
            Integer calories,

            @Size(max = 255, message = "Image URL can be at most 255 characters")
            @Pattern(regexp = "^$|^(https?://|/).*", message = "Image URL must start with http://, https:// or /")
            String imageUrl,

            @Size(max = 500, message = "Description can be at most 500 characters")
            String description,

            Set<Allergen> allergens,

            /* optional; null keeps the current value (new meals are active) */
            Boolean active) {
    }

    /** result = DELETED (no ratings) or DEACTIVATED (has ratings, history is kept). */
    public record DeleteMealResponse(Long id, String result, String message) {
    }
}
