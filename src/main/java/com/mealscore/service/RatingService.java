package com.mealscore.service;

import com.mealscore.dto.RatingDtos.*;
import com.mealscore.entity.Meal;
import com.mealscore.entity.Menu;
import com.mealscore.entity.Rating;
import com.mealscore.entity.User;
import com.mealscore.exception.ApiException;
import com.mealscore.repository.MealRepository;
import com.mealscore.repository.MenuRepository;
import com.mealscore.repository.RatingRepository;
import com.mealscore.repository.UserRepository;
import com.mealscore.security.AppUserDetails;
import com.mealscore.util.TextUtils;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Rate & comment. Business rules:
 * - one rating per user per dish per day (UNIQUE(user_id, menu_id, meal_id))
 * - score 1..5 (validation + CHECK constraint)
 * - only dishes of a menu whose date is today or earlier can be rated
 * - users edit / delete only their own ratings; admins can delete any rating
 * - admins moderate ratings but cannot rate or comment themselves
 */
@Service
@Transactional
public class RatingService {

    private final RatingRepository ratingRepository;
    private final MealRepository mealRepository;
    private final MenuRepository menuRepository;
    private final UserRepository userRepository;
    private final ScoreService scoreService;
    private final Clock clock;

    public RatingService(RatingRepository ratingRepository, MealRepository mealRepository,
                         MenuRepository menuRepository, UserRepository userRepository,
                         ScoreService scoreService, Clock clock) {
        this.ratingRepository = ratingRepository;
        this.mealRepository = mealRepository;
        this.menuRepository = menuRepository;
        this.userRepository = userRepository;
        this.scoreService = scoreService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<RatingResponse> listForMeal(Long mealId, Long currentUserId) {
        if (!mealRepository.existsById(mealId)) {
            throw ApiException.notFound("Meal not found");
        }
        return ratingRepository.findByMealWithDetails(mealId).stream()
                .map(r -> DtoMapper.toRating(r, currentUserId))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RatingResponse> listForUser(Long userId) {
        return ratingRepository.findByUserWithDetails(userId).stream()
                .map(r -> DtoMapper.toRating(r, userId))
                .toList();
    }

    public RatingResult create(Long mealId, RatingRequest request, AppUserDetails principal) {
        if (principal.isAdmin()) {
            throw ApiException.forbidden("Admins cannot rate or comment on meals");
        }
        Meal meal = mealRepository.findById(mealId).orElseThrow(() -> ApiException.notFound("Meal not found"));
        Menu menu = resolveMenu(request);

        if (!menu.containsMeal(mealId)) {
            throw ApiException.badRequest("'" + meal.getName() + "' is not on the menu of " + menu.getMenuDate());
        }
        if (menu.getMenuDate().isAfter(LocalDate.now(clock))) {
            throw ApiException.badRequest("You can only rate meals that have already been served");
        }
        if (ratingRepository.existsByUserIdAndMenuIdAndMealId(principal.getId(), menu.getId(), mealId)) {
            throw ApiException.conflict("You have already rated this dish for this day. Edit your rating instead.");
        }

        User user = userRepository.getReferenceById(principal.getId());
        Rating rating = new Rating(user, meal, menu, request.score(), TextUtils.trimToNull(request.comment()),
                LocalDateTime.now(clock));
        rating = ratingRepository.saveAndFlush(rating);
        return result(rating, principal.getId());
    }

    public RatingResult update(Long ratingId, RatingUpdateRequest request, AppUserDetails principal) {
        Rating rating = find(ratingId);
        if (!rating.getUser().getId().equals(principal.getId())) {
            throw ApiException.forbidden("You can only edit your own ratings");
        }
        rating.setScore(request.score());
        rating.setComment(TextUtils.trimToNull(request.comment()));
        ratingRepository.flush();
        return result(rating, principal.getId());
    }

    public RatingResult delete(Long ratingId, AppUserDetails principal) {
        Rating rating = find(ratingId);
        if (!principal.isAdmin() && !rating.getUser().getId().equals(principal.getId())) {
            throw ApiException.forbidden("You can only delete your own ratings");
        }
        Long mealId = rating.getMeal().getId();
        Long menuId = rating.getMenu().getId();
        LocalDate menuDate = rating.getMenu().getMenuDate();
        ratingRepository.delete(rating);
        ratingRepository.flush();
        return new RatingResult(null, mealId, menuId, menuDate, scoreService.dishScore(menuId, mealId),
                scoreService.dayScore(menuId), scoreService.mealScore(mealId));
    }

    // ---------- admin comment moderation ----------

    @Transactional(readOnly = true)
    public List<AdminComment> latestComments(int limit) {
        return ratingRepository.findLatestComments(PageRequest.of(0, clampLimit(limit, 200))).stream()
                .map(RatingService::toAdminRow)
                .toList();
    }

    /** All ratings of all users (with or without a comment), newest first. */
    @Transactional(readOnly = true)
    public List<AdminComment> latestRatings(int limit) {
        return ratingRepository.findLatestRatings(PageRequest.of(0, clampLimit(limit, 1000))).stream()
                .map(RatingService::toAdminRow)
                .toList();
    }

    private static int clampLimit(int limit, int max) {
        return Math.max(1, Math.min(limit, max));
    }

    private static AdminComment toAdminRow(Rating r) {
        return new AdminComment(r.getId(), r.getMeal().getId(), r.getMeal().getName(),
                r.getMenu().getMenuDate(), r.getScore(), r.getComment(), r.getUser().getId(),
                r.getUser().getName(), r.getUser().getEmail(), r.getCreatedAt());
    }

    /** Removes only the comment text; the star score stays. */
    public void deleteComment(Long ratingId) {
        Rating rating = find(ratingId);
        if (rating.getComment() == null) {
            throw ApiException.notFound("This rating has no comment");
        }
        rating.setComment(null);
    }

    // ---------- helpers ----------

    private Rating find(Long id) {
        return ratingRepository.findById(id).orElseThrow(() -> ApiException.notFound("Rating not found"));
    }

    /** menuId, else menuDate, else today's menu. */
    private Menu resolveMenu(RatingRequest request) {
        if (request.menuId() != null) {
            return menuRepository.findWithMealsById(request.menuId())
                    .orElseThrow(() -> ApiException.notFound("Menu not found"));
        }
        LocalDate date = request.menuDate() != null ? request.menuDate() : LocalDate.now(clock);
        return menuRepository.findByMenuDate(date)
                .orElseThrow(() -> ApiException.notFound("There is no menu for " + date));
    }

    private RatingResult result(Rating rating, Long currentUserId) {
        Long mealId = rating.getMeal().getId();
        Long menuId = rating.getMenu().getId();
        return new RatingResult(DtoMapper.toRating(rating, currentUserId), mealId, menuId,
                rating.getMenu().getMenuDate(), scoreService.dishScore(menuId, mealId),
                scoreService.dayScore(menuId), scoreService.mealScore(mealId));
    }
}
