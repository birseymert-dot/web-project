package com.mealscore.service;

import com.mealscore.dto.AuthDtos.UserResponse;
import com.mealscore.dto.MealDtos.MealSummary;
import com.mealscore.dto.MenuDtos.AdminMenuMeal;
import com.mealscore.dto.RatingDtos.RatingResponse;
import com.mealscore.dto.ScoreDto;
import com.mealscore.entity.Meal;
import com.mealscore.entity.Rating;
import com.mealscore.entity.User;
import com.mealscore.util.TextUtils;

import java.util.Comparator;

/** Entity -> DTO conversions shared by the services. */
public final class DtoMapper {

    /** Serving order: soup, main, side, dessert; then by name. */
    public static final Comparator<Meal> SERVING_ORDER =
            Comparator.comparing(Meal::getCategory).thenComparing(Meal::getName);

    private DtoMapper() {
    }

    public static UserResponse toUser(User u) {
        return new UserResponse(u.getId(), u.getName(), u.getEmail(), u.getRole(), u.getCreatedAt());
    }

    public static MealSummary toSummary(Meal m, ScoreDto score) {
        return new MealSummary(m.getId(), m.getName(), m.getCategory(), m.getCalories(), m.getImageUrl(),
                m.getAllergens(), m.isActive(), score == null ? ScoreDto.EMPTY : score);
    }

    public static AdminMenuMeal toAdminMenuMeal(Meal m) {
        return new AdminMenuMeal(m.getId(), m.getName(), m.getCategory(), m.getCalories(), m.isActive());
    }

    public static RatingResponse toRating(Rating r, Long currentUserId) {
        return new RatingResponse(
                r.getId(),
                r.getMeal().getId(),
                r.getMeal().getName(),
                r.getMeal().getCategory(),
                r.getMenu().getId(),
                r.getMenu().getMenuDate(),
                r.getScore(),
                r.getComment(),
                TextUtils.shortName(r.getUser().getName()),
                r.getCreatedAt(),
                currentUserId != null && currentUserId.equals(r.getUser().getId()));
    }
}
