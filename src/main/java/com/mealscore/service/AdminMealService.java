package com.mealscore.service;

import com.mealscore.dto.MealDtos.DeleteMealResponse;
import com.mealscore.dto.MealDtos.MealRequest;
import com.mealscore.dto.MealDtos.MealSummary;
import com.mealscore.dto.ScoreDto;
import com.mealscore.entity.Meal;
import com.mealscore.exception.ApiException;
import com.mealscore.repository.MealRepository;
import com.mealscore.repository.RatingRepository;
import com.mealscore.util.TextUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/** Admin: create, edit, delete meals. */
@Service
@Transactional
public class AdminMealService {

    private final MealRepository mealRepository;
    private final RatingRepository ratingRepository;
    private final ScoreService scoreService;

    public AdminMealService(MealRepository mealRepository, RatingRepository ratingRepository,
                            ScoreService scoreService) {
        this.mealRepository = mealRepository;
        this.ratingRepository = ratingRepository;
        this.scoreService = scoreService;
    }

    /** All meals, including inactive ones, with their average score. */
    @Transactional(readOnly = true)
    public List<MealSummary> list(String search) {
        String q = TextUtils.fold(search);
        Map<Long, ScoreDto> scores = scoreService.allMealScores();
        return mealRepository.findAllByOrderByNameAsc().stream()
                .filter(m -> q.isEmpty() || TextUtils.fold(m.getName()).contains(q))
                .map(m -> DtoMapper.toSummary(m, scores.get(m.getId())))
                .toList();
    }

    public MealSummary create(MealRequest request) {
        Meal meal = new Meal();
        apply(meal, request);
        meal.setActive(request.active() == null || request.active());
        meal = mealRepository.save(meal);
        return DtoMapper.toSummary(meal, ScoreDto.EMPTY);
    }

    public MealSummary update(Long id, MealRequest request) {
        Meal meal = find(id);
        apply(meal, request);
        if (request.active() != null) {
            meal.setActive(request.active());
        }
        return DtoMapper.toSummary(meal, scoreService.mealScore(id));
    }

    /** Meals with ratings are deactivated (is_active = false) instead of deleted, so rating history is kept. */
    public DeleteMealResponse delete(Long id) {
        Meal meal = find(id);
        if (ratingRepository.existsByMealId(id)) {
            meal.setActive(false);
            return new DeleteMealResponse(id, "DEACTIVATED",
                    "The meal has ratings, so it was deactivated instead of deleted.");
        }
        mealRepository.delete(meal);   // menu_meals rows are removed by ON DELETE CASCADE
        return new DeleteMealResponse(id, "DELETED", "The meal was deleted.");
    }

    private Meal find(Long id) {
        return mealRepository.findById(id).orElseThrow(() -> ApiException.notFound("Meal not found"));
    }

    private void apply(Meal meal, MealRequest r) {
        meal.setName(r.name().trim());
        meal.setCategory(r.category());
        meal.setCalories(r.calories());
        meal.setImageUrl(TextUtils.trimToNull(r.imageUrl()));
        meal.setDescription(TextUtils.trimToNull(r.description()));
        meal.setAllergens(r.allergens());
    }
}
