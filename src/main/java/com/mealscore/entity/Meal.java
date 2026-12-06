package com.mealscore.entity;

import jakarta.persistence.*;

import java.util.EnumSet;
import java.util.Set;

@Entity
@Table(name = "meals")
public class Meal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MealCategory category;

    private Integer calories;

    @Column(name = "image_url", length = 255)
    private String imageUrl;

    @Column(length = 500)
    private String description;

    @Convert(converter = AllergenSetConverter.class)
    @Column(length = 100)
    private Set<Allergen> allergens = EnumSet.noneOf(Allergen.class);

    /** Meals that already have ratings are deactivated instead of deleted, so rating history is kept. */
    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    public Meal() {
    }

    public Meal(String name, MealCategory category, Integer calories, String imageUrl, String description,
                Set<Allergen> allergens) {
        this.name = name;
        this.category = category;
        this.calories = calories;
        this.imageUrl = imageUrl;
        this.description = description;
        setAllergens(allergens);
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public MealCategory getCategory() { return category; }
    public void setCategory(MealCategory category) { this.category = category; }
    public Integer getCalories() { return calories; }
    public void setCalories(Integer calories) { this.calories = calories; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Set<Allergen> getAllergens() { return allergens; }

    public void setAllergens(Set<Allergen> allergens) {
        // always replace the set (instead of mutating it) so Hibernate detects the change
        this.allergens = (allergens == null || allergens.isEmpty())
                ? EnumSet.noneOf(Allergen.class)
                : EnumSet.copyOf(allergens);
    }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
