package com.mealscore.service;

import com.mealscore.dto.MenuDtos.AdminMenu;
import com.mealscore.dto.MenuDtos.MenuRequest;
import com.mealscore.dto.ScoreDto;
import com.mealscore.entity.Meal;
import com.mealscore.entity.Menu;
import com.mealscore.exception.ApiException;
import com.mealscore.repository.MealRepository;
import com.mealscore.repository.MenuRepository;
import com.mealscore.repository.RatingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.*;

/** Admin: create the menu of a date (one menu per day) by selecting its dishes. */
@Service
@Transactional
public class AdminMenuService {

    private final MenuRepository menuRepository;
    private final MealRepository mealRepository;
    private final RatingRepository ratingRepository;
    private final ScoreService scoreService;
    private final Clock clock;

    public AdminMenuService(MenuRepository menuRepository, MealRepository mealRepository,
                            RatingRepository ratingRepository, ScoreService scoreService, Clock clock) {
        this.menuRepository = menuRepository;
        this.mealRepository = mealRepository;
        this.ratingRepository = ratingRepository;
        this.scoreService = scoreService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<AdminMenu> list(LocalDate from, LocalDate to) {
        List<Menu> menus;
        if (from == null && to == null) {
            menus = menuRepository.findAllByOrderByMenuDateDesc();
        } else {
            LocalDate start = from != null ? from : LocalDate.of(2000, 1, 1);
            LocalDate end = to != null ? to : LocalDate.of(2999, 12, 31);
            if (end.isBefore(start)) {
                throw ApiException.badRequest("'to' must not be before 'from'");
            }
            menus = menuRepository.findByMenuDateBetweenOrderByMenuDateAsc(start, end);
        }
        Map<Long, ScoreDto> dayScores = scoreService.dayScores(menus.stream().map(Menu::getId).toList());
        return menus.stream().map(m -> toAdminMenu(m, dayScores.getOrDefault(m.getId(), ScoreDto.EMPTY))).toList();
    }

    @Transactional(readOnly = true)
    public AdminMenu get(Long id) {
        Menu menu = find(id);
        return toAdminMenu(menu, scoreService.dayScore(menu.getId()));
    }

    public AdminMenu create(MenuRequest request) {
        if (menuRepository.existsByMenuDate(request.menuDate())) {
            throw ApiException.conflict("A menu already exists for " + request.menuDate()
                    + ". Edit that menu instead (one menu per day).");
        }
        Menu menu = new Menu(request.menuDate());
        menu.getMeals().addAll(loadMeals(request.mealIds(), Set.of()));
        menu = menuRepository.save(menu);
        return toAdminMenu(menu, ScoreDto.EMPTY);
    }

    public AdminMenu update(Long id, MenuRequest request) {
        Menu menu = find(id);
        boolean hasRatings = ratingRepository.existsByMenuId(id);

        if (!menu.getMenuDate().equals(request.menuDate())) {
            menuRepository.findByMenuDate(request.menuDate()).ifPresent(other -> {
                throw ApiException.conflict("A menu already exists for " + request.menuDate());
            });
            if (hasRatings && request.menuDate().isAfter(LocalDate.now(clock))) {
                throw ApiException.conflict("This menu already has ratings, so it cannot be moved to a future date");
            }
            menu.setMenuDate(request.menuDate());
        }

        Set<Long> currentIds = new HashSet<>();
        menu.getMeals().forEach(m -> currentIds.add(m.getId()));
        Set<Long> newIds = new LinkedHashSet<>(request.mealIds());
        for (Long removedId : currentIds) {
            if (!newIds.contains(removedId) && ratingRepository.existsByMenuIdAndMealId(id, removedId)) {
                String name = menu.getMeals().stream().filter(m -> m.getId().equals(removedId))
                        .map(Meal::getName).findFirst().orElse("#" + removedId);
                throw ApiException.conflict("'" + name + "' already has ratings on this day and cannot be removed");
            }
        }
        List<Meal> meals = loadMeals(request.mealIds(), currentIds);
        menu.getMeals().clear();
        menu.getMeals().addAll(meals);
        return toAdminMenu(menu, scoreService.dayScore(menu.getId()));
    }

    public void delete(Long id) {
        Menu menu = find(id);
        if (ratingRepository.existsByMenuId(id)) {
            throw ApiException.conflict("This menu already has ratings and cannot be deleted");
        }
        menuRepository.delete(menu);
    }

    private Menu find(Long id) {
        return menuRepository.findWithMealsById(id)
                .orElseThrow(() -> ApiException.notFound("Menu not found"));
    }

    /** Loads the selected meals. Inactive meals can only stay on a menu if they were already on it. */
    private List<Meal> loadMeals(List<Long> mealIds, Set<Long> alreadyOnMenu) {
        Set<Long> unique = new LinkedHashSet<>(mealIds);
        List<Meal> meals = mealRepository.findAllById(unique);
        if (meals.size() != unique.size()) {
            Set<Long> found = new HashSet<>();
            meals.forEach(m -> found.add(m.getId()));
            unique.removeAll(found);
            throw ApiException.badRequest("Meal(s) not found: " + unique);
        }
        for (Meal meal : meals) {
            if (!meal.isActive() && !alreadyOnMenu.contains(meal.getId())) {
                throw ApiException.badRequest("'" + meal.getName() + "' is not active and cannot be added to a menu");
            }
        }
        return meals;
    }

    private AdminMenu toAdminMenu(Menu menu, ScoreDto dayScore) {
        return new AdminMenu(menu.getId(), menu.getMenuDate(), menu.getMenuDate().getDayOfWeek(),
                menu.getMeals().stream().sorted(DtoMapper.SERVING_ORDER).map(DtoMapper::toAdminMenuMeal).toList(),
                dayScore);
    }
}
