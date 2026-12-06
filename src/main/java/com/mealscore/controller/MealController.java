package com.mealscore.controller;

import com.mealscore.dto.MealDtos.MealDetail;
import com.mealscore.dto.MealDtos.MealSummary;
import com.mealscore.dto.RatingDtos.RatingRequest;
import com.mealscore.dto.RatingDtos.RatingResponse;
import com.mealscore.dto.RatingDtos.RatingResult;
import com.mealscore.entity.Allergen;
import com.mealscore.entity.MealCategory;
import com.mealscore.security.AppUserDetails;
import com.mealscore.service.MealService;
import com.mealscore.service.RatingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/meals")
public class MealController {

    private final MealService mealService;
    private final RatingService ratingService;

    public MealController(MealService mealService, RatingService ratingService) {
        this.mealService = mealService;
        this.ratingService = ratingService;
    }

    /** Search / filter active meals, e.g. /api/meals?search=corba&category=SOUP&excludeAllergens=GLUTEN */
    @GetMapping
    public List<MealSummary> search(@RequestParam(required = false) String search,
                                    @RequestParam(required = false) MealCategory category,
                                    @RequestParam(required = false) List<Allergen> excludeAllergens) {
        return mealService.search(search, category, excludeAllergens);
    }

    /** Highest rated meals (min. 3 ratings). */
    @GetMapping("/top")
    public List<MealSummary> top(@RequestParam(defaultValue = "10") int limit) {
        return mealService.top(limit);
    }

    /** Lowest rated meals (min. 3 ratings). */
    @GetMapping("/worst")
    public List<MealSummary> worst(@RequestParam(defaultValue = "10") int limit) {
        return mealService.worst(limit);
    }

    /** Meal detail with average score, rating distribution and the days it is served. */
    @GetMapping("/{id}")
    public MealDetail detail(@PathVariable Long id, @AuthenticationPrincipal AppUserDetails user) {
        return mealService.detail(id, MenuController.userId(user));
    }

    /** All ratings / comments of a meal, newest first. */
    @GetMapping("/{id}/ratings")
    public List<RatingResponse> ratings(@PathVariable Long id, @AuthenticationPrincipal AppUserDetails user) {
        return ratingService.listForMeal(id, MenuController.userId(user));
    }

    /** Rate a dish (logged-in users). Without menuId / menuDate the rating is for today's menu. */
    @PostMapping("/{id}/ratings")
    @ResponseStatus(HttpStatus.CREATED)
    public RatingResult rate(@PathVariable Long id, @Valid @RequestBody RatingRequest body,
                             @AuthenticationPrincipal AppUserDetails user) {
        return ratingService.create(id, body, user);
    }
}
