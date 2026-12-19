package com.mealscore.repository;

import com.mealscore.entity.Rating;
import com.mealscore.repository.projection.*;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * All scores are calculated in the database with SQL aggregate functions (AVG, COUNT, GROUP BY).
 */
public interface RatingRepository extends JpaRepository<Rating, Long> {

    String PKG = "com.mealscore.repository.projection.";

    // ---------- dish score of a day / overall day score ----------

    @Query("select new " + PKG + "MenuMealScoreRow(r.menu.id, r.meal.id, avg(r.score), count(r)) "
            + "from Rating r where r.menu.id in :menuIds group by r.menu.id, r.meal.id")
    List<MenuMealScoreRow> findDishScores(Collection<Long> menuIds);

    @Query("select new " + PKG + "MenuScoreRow(r.menu.id, avg(r.score), count(r)) "
            + "from Rating r where r.menu.id in :menuIds group by r.menu.id")
    List<MenuScoreRow> findDayScores(Collection<Long> menuIds);

    // ---------- meal score (all days) ----------

    @Query("select new " + PKG + "MealScoreRow(r.meal.id, avg(r.score), count(r)) "
            + "from Rating r group by r.meal.id")
    List<MealScoreRow> findAllMealScores();

    @Query("select new " + PKG + "MealScoreRow(r.meal.id, avg(r.score), count(r)) "
            + "from Rating r where r.meal.id = :mealId group by r.meal.id")
    Optional<MealScoreRow> findMealScore(Long mealId);

    /** Rows of [score, count]: how many 1..5 star ratings a meal has. */
    @Query("select r.score, count(r) from Rating r where r.meal.id = :mealId group by r.score")
    List<Object[]> findDistribution(Long mealId);

    // ---------- rankings (min. N ratings) ----------

    @Query("select new " + PKG + "MealScoreRow(r.meal.id, avg(r.score), count(r)) "
            + "from Rating r where r.meal.active = true group by r.meal.id having count(r) >= :minCount "
            + "order by avg(r.score) desc, count(r) desc")
    List<MealScoreRow> findTop(long minCount, Pageable pageable);

    @Query("select new " + PKG + "MealScoreRow(r.meal.id, avg(r.score), count(r)) "
            + "from Rating r where r.meal.active = true group by r.meal.id having count(r) >= :minCount "
            + "order by avg(r.score) asc, count(r) desc")
    List<MealScoreRow> findWorst(long minCount, Pageable pageable);

    // ---------- lists ----------

    @Query("select r from Rating r join fetch r.user join fetch r.menu "
            + "where r.meal.id = :mealId order by r.createdAt desc")
    List<Rating> findByMealWithDetails(Long mealId);

    @Query("select r from Rating r join fetch r.meal join fetch r.menu "
            + "where r.user.id = :userId order by r.menu.menuDate desc, r.createdAt desc")
    List<Rating> findByUserWithDetails(Long userId);

    @Query("select r from Rating r join fetch r.user join fetch r.meal join fetch r.menu "
            + "where r.comment is not null and r.comment <> '' order by r.createdAt desc")
    List<Rating> findLatestComments(Pageable pageable);

    @Query("select r from Rating r join fetch r.user join fetch r.meal join fetch r.menu "
            + "order by r.createdAt desc, r.id desc")
    List<Rating> findLatestRatings(Pageable pageable);

    @Query("select r from Rating r where r.user.id = :userId and r.menu.id in :menuIds")
    List<Rating> findByUserAndMenus(Long userId, Collection<Long> menuIds);

    // ---------- business rule checks ----------

    boolean existsByUserIdAndMenuIdAndMealId(Long userId, Long menuId, Long mealId);

    boolean existsByMealId(Long mealId);

    boolean existsByMenuId(Long menuId);

    boolean existsByMenuIdAndMealId(Long menuId, Long mealId);

    long countByMenuId(Long menuId);

    // ---------- statistics ----------

    @Query("select count(r) from Rating r where r.comment is not null and r.comment <> ''")
    long countComments();

    @Query("select new " + PKG + "CategoryStatRow(r.meal.category, count(r), avg(r.score)) "
            + "from Rating r group by r.meal.category")
    List<CategoryStatRow> findCategoryStats();

    @Query("select new " + PKG + "DateScoreRow(r.menu.menuDate, avg(r.score), count(r)) "
            + "from Rating r where r.menu.menuDate between :from and :to group by r.menu.menuDate")
    List<DateScoreRow> findDailyScores(LocalDate from, LocalDate to);
}
