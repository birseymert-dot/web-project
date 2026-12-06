package com.mealscore.dto;

import com.mealscore.entity.MealCategory;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;

public final class RatingDtos {

    private RatingDtos() {
    }

    /**
     * New rating. The day can be given with menuId or menuDate; if both are empty, today's menu is used.
     */
    public record RatingRequest(
            @NotNull(message = "Score is required")
            @Min(value = 1, message = "Score must be between 1 and 5")
            @Max(value = 5, message = "Score must be between 1 and 5")
            Integer score,

            @Size(max = 300, message = "Comment can be at most 300 characters")
            String comment,

            Long menuId,
            LocalDate menuDate) {
    }

    public record RatingUpdateRequest(
            @NotNull(message = "Score is required")
            @Min(value = 1, message = "Score must be between 1 and 5")
            @Max(value = 5, message = "Score must be between 1 and 5")
            Integer score,

            @Size(max = 300, message = "Comment can be at most 300 characters")
            String comment) {
    }

    public record RatingResponse(
            Long id,
            Long mealId,
            String mealName,
            MealCategory mealCategory,
            Long menuId,
            LocalDate menuDate,
            int score,
            String comment,
            String authorName,
            LocalDateTime createdAt,
            boolean mine) {
    }

    /** The current user's own rating of a dish on a day (null if not rated yet). */
    public record MyRating(Long id, int score, String comment) {
    }

    /**
     * Returned after create / update / delete so the page can refresh the scores instantly.
     * rating is null after a delete.
     */
    public record RatingResult(
            RatingResponse rating,
            Long mealId,
            Long menuId,
            LocalDate menuDate,
            ScoreDto dishScore,
            ScoreDto dayScore,
            ScoreDto mealScore) {
    }

    /** Comment row for the admin moderation page. */
    public record AdminComment(
            Long id,
            Long mealId,
            String mealName,
            LocalDate menuDate,
            int score,
            String comment,
            Long authorId,
            String authorName,
            String authorEmail,
            LocalDateTime createdAt) {
    }
}
