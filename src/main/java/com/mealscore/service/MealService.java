package com.mealscore.service;

import com.mealscore.dto.MealDtos.MealDetail;
import com.mealscore.dto.MealDtos.MealSummary;
import com.mealscore.dto.MealDtos.Serving;
import com.mealscore.dto.RatingDtos.MyRating;
import com.mealscore.dto.ScoreDto;
import com.mealscore.entity.Allergen;
import com.mealscore.entity.Meal;
import com.mealscore.entity.MealCategory;
import com.mealscore.entity.Menu;
import com.mealscore.exception.ApiException;
import com.mealscore.repository.MealRepository;
import com.mealscore.repository.MenuRepository;
import com.mealscore.repository.RatingRepository;
import com.mealscore.repository.projection.MealScoreRow;
import com.mealscore.util.TextUtils;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Public meal endpoints: search, detail, top / worst rankings. */
@Service
@Transactional(readOnly = true)
public class MealService {

    /** A meal needs at least this many ratings to appear in the top / worst lists. */
    public static final long MIN_RATINGS_FOR_RANKING = 3;

    private final MealRepository mealRepository;
    private final MenuRepository menuRepository;
    private final RatingRepository ratingRepository;
    private final ScoreService scoreService;
    private final Clock clock;

    public MealService(MealRepository mealRepository, MenuRepository menuRepository,
                       RatingRepository ratingRepository, ScoreService scoreService, Clock clock) {
        this.mealRepository = mealRepository;
        this.menuRepository = menuRepository;
        this.ratingRepository = ratingRepository;
        this.scoreService = scoreService;
        this.clock = clock;
    }

    /**
     * Active meals filtered by name (Turkish letters are ignored: "corba" finds "Çorba"), category and
     * allergens to exclude (e.g. GLUTEN -> only gluten-free meals).
     */
    public List<MealSummary> search(String search, MealCategory category, Collection<Allergen> excludeAllergens) {
        String q = TextUtils.fold(search);
        Set<Allergen> excluded = excludeAllergens == null ? Set.of() : new HashSet<>(excludeAllergens);
        Map<Long, ScoreDto> scores = scoreService.allMealScores();
        return mealRepository.findByActiveTrueOrderByNameAsc().stream()
                .filter(m -> q.isEmpty() || TextUtils.fold(m.getName()).contains(q))
                .filter(m -> category == null || m.getCategory() == category)
                .filter(m -> Collections.disjoint(m.getAllergens(), excluded))
                .map(m -> DtoMapper.toSummary(m, scores.get(m.getId())))
                .toList();
    }

    public MealDetail detail(Long id, Long userId) {
        Meal meal = mealRepository.findById(id).orElseThrow(() -> ApiException.notFound("Meal not found"));

        Map<Integer, Long> distribution = new LinkedHashMap<>();
        for (int star = 5; star >= 1; star--) {
            distribution.put(star, 0L);
        }
        for (Object[] row : ratingRepository.findDistribution(id)) {
            distribution.put(((Number) row[0]).intValue(), ((Number) row[1]).longValue());
        }

        LocalDate today = LocalDate.now(clock);
        List<Menu> menus = menuRepository.findServingsOfMeal(id, today.minusDays(30), today.plusDays(14));
        List<Long> menuIds = menus.stream().map(Menu::getId).toList();
        Map<Long, Map<Long, ScoreDto>> dishScores = scoreService.dishScores(menuIds);
        Map<Long, Map<Long, MyRating>> mine = scoreService.myRatings(userId, menuIds);
        List<Serving> servings = menus.stream()
                .map(mn -> new Serving(mn.getId(), mn.getMenuDate(), !mn.getMenuDate().isAfter(today),
                        dishScores.getOrDefault(mn.getId(), Map.of()).getOrDefault(id, ScoreDto.EMPTY),
                        mine.getOrDefault(mn.getId(), Map.of()).get(id)))
                .toList();

        return new MealDetail(meal.getId(), meal.getName(), meal.getCategory(), meal.getCalories(),
                meal.getImageUrl(), meal.getDescription(), meal.getAllergens(), meal.isActive(),
                scoreService.mealScore(id), distribution, servings);
    }

    public List<MealSummary> top(int limit) {
        return ranked(ratingRepository.findTop(MIN_RATINGS_FOR_RANKING, PageRequest.of(0, clamp(limit))));
    }

    public List<MealSummary> worst(int limit) {
        return ranked(ratingRepository.findWorst(MIN_RATINGS_FOR_RANKING, PageRequest.of(0, clamp(limit))));
    }

    private List<MealSummary> ranked(List<MealScoreRow> rows) {
        Map<Long, Meal> meals = mealRepository.findAllById(rows.stream().map(MealScoreRow::mealId).toList())
                .stream().collect(Collectors.toMap(Meal::getId, Function.identity()));
        return rows.stream()
                .filter(r -> meals.containsKey(r.mealId()))
                .map(r -> DtoMapper.toSummary(meals.get(r.mealId()), ScoreDto.of(r.average(), r.count())))
                .toList();
    }

    private static int clamp(int limit) {
        return Math.max(1, Math.min(limit, 50));
    }
}
