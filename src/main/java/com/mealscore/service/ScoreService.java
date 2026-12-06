package com.mealscore.service;

import com.mealscore.dto.RatingDtos.MyRating;
import com.mealscore.dto.ScoreDto;
import com.mealscore.entity.Rating;
import com.mealscore.repository.RatingRepository;
import com.mealscore.repository.projection.MealScoreRow;
import com.mealscore.repository.projection.MenuMealScoreRow;
import com.mealscore.repository.projection.MenuScoreRow;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/** Reads dish scores, day scores and meal scores (aggregate queries) and puts them into maps. */
@Service
@Transactional(readOnly = true)
public class ScoreService {

    private final RatingRepository ratingRepository;

    public ScoreService(RatingRepository ratingRepository) {
        this.ratingRepository = ratingRepository;
    }

    /** menuId -> (mealId -> dish score of that day) */
    public Map<Long, Map<Long, ScoreDto>> dishScores(Collection<Long> menuIds) {
        Map<Long, Map<Long, ScoreDto>> result = new HashMap<>();
        if (menuIds.isEmpty()) {
            return result;
        }
        for (MenuMealScoreRow row : ratingRepository.findDishScores(menuIds)) {
            result.computeIfAbsent(row.menuId(), k -> new HashMap<>())
                    .put(row.mealId(), ScoreDto.of(row.average(), row.count()));
        }
        return result;
    }

    /** menuId -> overall day score */
    public Map<Long, ScoreDto> dayScores(Collection<Long> menuIds) {
        Map<Long, ScoreDto> result = new HashMap<>();
        if (menuIds.isEmpty()) {
            return result;
        }
        for (MenuScoreRow row : ratingRepository.findDayScores(menuIds)) {
            result.put(row.menuId(), ScoreDto.of(row.average(), row.count()));
        }
        return result;
    }

    public ScoreDto dishScore(Long menuId, Long mealId) {
        return dishScores(List.of(menuId)).getOrDefault(menuId, Map.of()).getOrDefault(mealId, ScoreDto.EMPTY);
    }

    public ScoreDto dayScore(Long menuId) {
        return dayScores(List.of(menuId)).getOrDefault(menuId, ScoreDto.EMPTY);
    }

    /** mealId -> all-time score */
    public Map<Long, ScoreDto> allMealScores() {
        Map<Long, ScoreDto> result = new HashMap<>();
        for (MealScoreRow row : ratingRepository.findAllMealScores()) {
            result.put(row.mealId(), ScoreDto.of(row.average(), row.count()));
        }
        return result;
    }

    public ScoreDto mealScore(Long mealId) {
        return ratingRepository.findMealScore(mealId)
                .map(row -> ScoreDto.of(row.average(), row.count()))
                .orElse(ScoreDto.EMPTY);
    }

    /** menuId -> (mealId -> the user's own rating). Empty for guests. */
    public Map<Long, Map<Long, MyRating>> myRatings(Long userId, Collection<Long> menuIds) {
        Map<Long, Map<Long, MyRating>> result = new HashMap<>();
        if (userId == null || menuIds.isEmpty()) {
            return result;
        }
        for (Rating r : ratingRepository.findByUserAndMenus(userId, menuIds)) {
            result.computeIfAbsent(r.getMenu().getId(), k -> new HashMap<>())
                    .put(r.getMeal().getId(), new MyRating(r.getId(), r.getScore(), r.getComment()));
        }
        return result;
    }
}
