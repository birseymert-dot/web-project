package com.mealscore.service;

import com.mealscore.dto.AdminDtos.*;
import com.mealscore.dto.ScoreDto;
import com.mealscore.entity.MealCategory;
import com.mealscore.repository.MealRepository;
import com.mealscore.repository.MenuRepository;
import com.mealscore.repository.RatingRepository;
import com.mealscore.repository.UserRepository;
import com.mealscore.repository.projection.CategoryStatRow;
import com.mealscore.repository.projection.DateScoreRow;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

/** Admin dashboard numbers for the charts. */
@Service
@Transactional(readOnly = true)
public class StatsService {

    private final UserRepository userRepository;
    private final MealRepository mealRepository;
    private final MenuRepository menuRepository;
    private final RatingRepository ratingRepository;
    private final MealService mealService;
    private final Clock clock;

    public StatsService(UserRepository userRepository, MealRepository mealRepository, MenuRepository menuRepository,
                        RatingRepository ratingRepository, MealService mealService, Clock clock) {
        this.userRepository = userRepository;
        this.mealRepository = mealRepository;
        this.menuRepository = menuRepository;
        this.ratingRepository = ratingRepository;
        this.mealService = mealService;
        this.clock = clock;
    }

    public Stats stats(int weeks) {
        int weekCount = Math.max(1, Math.min(weeks, 52));
        Totals totals = new Totals(userRepository.count(), mealRepository.count(), mealRepository.countByActiveTrue(),
                menuRepository.count(), ratingRepository.count(), ratingRepository.countComments());
        return new Stats(totals, weeklyAverages(weekCount), categoryStats(), mealService.top(5), mealService.worst(5));
    }

    /** Average score of every week (weighted by number of ratings), oldest week first. */
    private List<WeeklyAverage> weeklyAverages(int weeks) {
        LocalDate thisMonday = LocalDate.now(clock).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate firstMonday = thisMonday.minusWeeks(weeks - 1L);
        Map<LocalDate, double[]> sums = new TreeMap<>();   // weekStart -> [sum of scores, count]
        for (int i = 0; i < weeks; i++) {
            sums.put(firstMonday.plusWeeks(i), new double[2]);
        }
        for (DateScoreRow row : ratingRepository.findDailyScores(firstMonday, thisMonday.plusDays(6))) {
            LocalDate monday = row.date().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            double[] acc = sums.get(monday);
            if (acc != null && row.count() != null && row.average() != null) {
                acc[0] += row.average() * row.count();
                acc[1] += row.count();
            }
        }
        List<WeeklyAverage> result = new ArrayList<>();
        sums.forEach((monday, acc) -> {
            ScoreDto s = acc[1] == 0 ? ScoreDto.EMPTY : ScoreDto.of(acc[0] / acc[1], (long) acc[1]);
            result.add(new WeeklyAverage(monday, s.average(), s.count()));
        });
        return result;
    }

    /** Ratings per category (every category is listed, also with 0 ratings). */
    private List<CategoryStat> categoryStats() {
        Map<MealCategory, CategoryStat> map = new EnumMap<>(MealCategory.class);
        for (MealCategory c : MealCategory.values()) {
            map.put(c, new CategoryStat(c, null, 0));
        }
        for (CategoryStatRow row : ratingRepository.findCategoryStats()) {
            ScoreDto s = ScoreDto.of(row.average(), row.count());
            map.put(row.category(), new CategoryStat(row.category(), s.average(), s.count()));
        }
        return new ArrayList<>(map.values());
    }
}
