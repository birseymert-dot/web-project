package com.mealscore.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/** Stores a set of allergens as a comma separated string, e.g. "GLUTEN,LACTOSE". */
@Converter
public class AllergenSetConverter implements AttributeConverter<Set<Allergen>, String> {

    @Override
    public String convertToDatabaseColumn(Set<Allergen> allergens) {
        if (allergens == null || allergens.isEmpty()) {
            return null;
        }
        return allergens.stream().sorted().map(Enum::name).collect(Collectors.joining(","));
    }

    @Override
    public Set<Allergen> convertToEntityAttribute(String value) {
        EnumSet<Allergen> result = EnumSet.noneOf(Allergen.class);
        if (value == null || value.isBlank()) {
            return result;
        }
        for (String part : value.split(",")) {
            String name = part.trim().toUpperCase(Locale.ROOT);
            if (!name.isEmpty()) {
                try {
                    result.add(Allergen.valueOf(name));
                } catch (IllegalArgumentException ignored) {
                    // unknown value in the database: skip it
                }
            }
        }
        return result;
    }
}
