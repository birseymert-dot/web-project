package com.mealscore.entity;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Set;

/** The single meal of one day. Its dishes are stored in the menu_meals join table. */
@Entity
@Table(name = "menus")
public class Menu {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "menu_date", nullable = false, unique = true)
    private LocalDate menuDate;

    @ManyToMany
    @JoinTable(name = "menu_meals",
            joinColumns = @JoinColumn(name = "menu_id"),
            inverseJoinColumns = @JoinColumn(name = "meal_id"))
    private Set<Meal> meals = new LinkedHashSet<>();

    public Menu() {
    }

    public Menu(LocalDate menuDate) {
        this.menuDate = menuDate;
    }

    public boolean containsMeal(Long mealId) {
        return meals.stream().anyMatch(m -> m.getId().equals(mealId));
    }

    public Long getId() { return id; }
    public LocalDate getMenuDate() { return menuDate; }
    public void setMenuDate(LocalDate menuDate) { this.menuDate = menuDate; }
    public Set<Meal> getMeals() { return meals; }
}
