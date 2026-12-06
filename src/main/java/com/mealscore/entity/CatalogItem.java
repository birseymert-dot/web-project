package com.mealscore.entity;

import jakarta.persistence.*;

/** Entry of the Turkish meal catalog, used for the admin autocomplete. */
@Entity
@Table(name = "catalog_items")
public class CatalogItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 120)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MealCategory category;

    private Integer calories;

    public CatalogItem() {
    }

    public CatalogItem(String name, MealCategory category, Integer calories) {
        this.name = name;
        this.category = category;
        this.calories = calories;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public MealCategory getCategory() { return category; }
    public Integer getCalories() { return calories; }
}
