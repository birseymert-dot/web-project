package com.mealscore.controller.admin;

import com.mealscore.dto.MealDtos.DeleteMealResponse;
import com.mealscore.dto.MealDtos.MealDetail;
import com.mealscore.dto.MealDtos.MealRequest;
import com.mealscore.dto.MealDtos.MealSummary;
import com.mealscore.service.AdminMealService;
import com.mealscore.service.MealService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/meals")
public class AdminMealController {

    private final AdminMealService adminMealService;
    private final MealService mealService;

    public AdminMealController(AdminMealService adminMealService, MealService mealService) {
        this.adminMealService = adminMealService;
        this.mealService = mealService;
    }

    /** All meals (also inactive) with their average score. */
    @GetMapping
    public List<MealSummary> list(@RequestParam(required = false) String search) {
        return adminMealService.list(search);
    }

    @GetMapping("/{id}")
    public MealDetail get(@PathVariable Long id) {
        return mealService.detail(id, null);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MealSummary create(@Valid @RequestBody MealRequest body) {
        return adminMealService.create(body);
    }

    @PutMapping("/{id}")
    public MealSummary update(@PathVariable Long id, @Valid @RequestBody MealRequest body) {
        return adminMealService.update(id, body);
    }

    /** Deletes the meal, or deactivates it if it already has ratings. */
    @DeleteMapping("/{id}")
    public DeleteMealResponse delete(@PathVariable Long id) {
        return adminMealService.delete(id);
    }
}
