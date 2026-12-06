package com.mealscore.dto;

import com.mealscore.dto.RatingDtos.MyRating;
import com.mealscore.entity.Allergen;
import com.mealscore.entity.MealCategory;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

public final class MenuDtos {

    private MenuDtos() {
    }

    /** One dish of a day's meal with its score for that day. myRating is only filled for logged-in users. */
    public record Dish(
            Long mealId,
            String name,
            MealCategory category,
            Integer calories,
            String imageUrl,
            Set<Allergen> allergens,
            ScoreDto score,
            MyRating myRating) {
    }

    /**
     * The meal of one day. menuId is null and dishes is empty when no menu was published for that date.
     * ratable = a menu exists and its date is today or earlier.
     */
    public record MenuDay(
            Long menuId,
            LocalDate date,
            DayOfWeek dayOfWeek,
            boolean ratable,
            List<Dish> dishes,
            ScoreDto dayScore) {
    }

    /** Monday–Friday menu of one week. */
    public record WeekMenu(
            LocalDate weekStart,
            LocalDate weekEnd,
            LocalDate previousWeekStart,
            LocalDate nextWeekStart,
            List<MenuDay> days) {
    }

    public record MenuRequest(
            @NotNull(message = "Menu date is required")
            LocalDate menuDate,

            @NotEmpty(message = "Select at least one dish")
            @Size(max = 10, message = "A menu can have at most 10 dishes")
            List<@NotNull Long> mealIds) {
    }

    public record AdminMenuMeal(Long id, String name, MealCategory category, Integer calories, boolean active) {
    }

    public record AdminMenu(Long id, LocalDate menuDate, DayOfWeek dayOfWeek, List<AdminMenuMeal> meals,
                            ScoreDto dayScore) {
    }
}
