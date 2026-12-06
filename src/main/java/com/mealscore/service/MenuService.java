package com.mealscore.service;

import com.mealscore.dto.MenuDtos.Dish;
import com.mealscore.dto.MenuDtos.MenuDay;
import com.mealscore.dto.MenuDtos.WeekMenu;
import com.mealscore.dto.RatingDtos.MyRating;
import com.mealscore.dto.ScoreDto;
import com.mealscore.entity.Meal;
import com.mealscore.entity.Menu;
import com.mealscore.repository.MenuRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Public menu pages: today's menu and the weekly menu with dish scores and day scores. */
@Service
@Transactional(readOnly = true)
public class MenuService {

    private final MenuRepository menuRepository;
    private final ScoreService scoreService;
    private final Clock clock;

    public MenuService(MenuRepository menuRepository, ScoreService scoreService, Clock clock) {
        this.menuRepository = menuRepository;
        this.scoreService = scoreService;
        this.clock = clock;
    }

    public MenuDay getToday(Long userId) {
        return getByDate(LocalDate.now(clock), userId);
    }

    public MenuDay getByDate(LocalDate date, Long userId) {
        List<Menu> menus = menuRepository.findByMenuDate(date).map(List::of).orElse(List.of());
        return buildDays(menus, List.of(date), userId).get(0);
    }

    /** Monday–Friday of the week that contains the given day (default: this week). */
    public WeekMenu getWeek(LocalDate anyDayOfWeek, Long userId) {
        LocalDate base = anyDayOfWeek == null ? LocalDate.now(clock) : anyDayOfWeek;
        LocalDate start = base.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate end = start.plusDays(4);
        List<Menu> menus = menuRepository.findByMenuDateBetweenOrderByMenuDateAsc(start, end);
        List<LocalDate> dates = start.datesUntil(end.plusDays(1)).toList();
        return new WeekMenu(start, end, start.minusWeeks(1), start.plusWeeks(1), buildDays(menus, dates, userId));
    }

    private List<MenuDay> buildDays(List<Menu> menus, List<LocalDate> dates, Long userId) {
        Map<LocalDate, Menu> byDate = menus.stream()
                .collect(Collectors.toMap(Menu::getMenuDate, Function.identity()));
        List<Long> menuIds = menus.stream().map(Menu::getId).toList();

        Map<Long, Map<Long, ScoreDto>> dishScores = scoreService.dishScores(menuIds);
        Map<Long, ScoreDto> dayScores = scoreService.dayScores(menuIds);
        Map<Long, Map<Long, MyRating>> mine = scoreService.myRatings(userId, menuIds);
        LocalDate today = LocalDate.now(clock);

        List<MenuDay> days = new ArrayList<>();
        for (LocalDate date : dates) {
            Menu menu = byDate.get(date);
            if (menu == null) {
                days.add(new MenuDay(null, date, date.getDayOfWeek(), false, List.of(), ScoreDto.EMPTY));
                continue;
            }
            Map<Long, ScoreDto> scores = dishScores.getOrDefault(menu.getId(), Map.of());
            Map<Long, MyRating> myRatings = mine.getOrDefault(menu.getId(), Map.of());
            List<Dish> dishes = menu.getMeals().stream()
                    .sorted(DtoMapper.SERVING_ORDER)
                    .map(meal -> toDish(meal, scores.getOrDefault(meal.getId(), ScoreDto.EMPTY),
                            myRatings.get(meal.getId())))
                    .toList();
            days.add(new MenuDay(menu.getId(), date, date.getDayOfWeek(), !date.isAfter(today), dishes,
                    dayScores.getOrDefault(menu.getId(), ScoreDto.EMPTY)));
        }
        return days;
    }

    private Dish toDish(Meal meal, ScoreDto score, MyRating myRating) {
        return new Dish(meal.getId(), meal.getName(), meal.getCategory(), meal.getCalories(), meal.getImageUrl(),
                meal.getAllergens(), score, myRating);
    }
}
