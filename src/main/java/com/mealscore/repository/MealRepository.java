package com.mealscore.repository;

import com.mealscore.entity.Meal;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MealRepository extends JpaRepository<Meal, Long> {

    List<Meal> findAllByOrderByNameAsc();

    List<Meal> findByActiveTrueOrderByNameAsc();

    long countByActiveTrue();
}
