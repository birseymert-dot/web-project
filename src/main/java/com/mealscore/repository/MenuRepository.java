package com.mealscore.repository;

import com.mealscore.entity.Menu;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface MenuRepository extends JpaRepository<Menu, Long> {

    @EntityGraph(attributePaths = "meals")
    Optional<Menu> findByMenuDate(LocalDate menuDate);

    @EntityGraph(attributePaths = "meals")
    Optional<Menu> findWithMealsById(Long id);

    @EntityGraph(attributePaths = "meals")
    List<Menu> findByMenuDateBetweenOrderByMenuDateAsc(LocalDate from, LocalDate to);

    @EntityGraph(attributePaths = "meals")
    List<Menu> findAllByOrderByMenuDateDesc();

    boolean existsByMenuDate(LocalDate menuDate);

    /** Menus (days) on which the given meal was / will be served, newest first. */
    @Query("select mn from Menu mn join mn.meals m where m.id = :mealId "
            + "and mn.menuDate between :from and :to order by mn.menuDate desc")
    List<Menu> findServingsOfMeal(Long mealId, LocalDate from, LocalDate to);
}
