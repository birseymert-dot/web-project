package com.mealscore.config;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mealscore.entity.CatalogItem;
import com.mealscore.entity.MealCategory;
import com.mealscore.repository.CatalogItemRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * Loads the Turkish meal catalog from turkish-meals.json into catalog_items when the application
 * starts for the first time (the table is empty). All other initial data comes from data.sql.
 */
@Component
public class CatalogLoader implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CatalogLoader.class);

    private final CatalogItemRepository catalogRepository;
    private final ObjectMapper objectMapper;

    public CatalogLoader(CatalogItemRepository catalogRepository, ObjectMapper objectMapper) {
        this.catalogRepository = catalogRepository;
        this.objectMapper = objectMapper;
    }

    record CatalogSeed(String name, MealCategory category, Integer calories) {
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws IOException {
        if (catalogRepository.count() > 0) {
            return;
        }
        try (InputStream in = new ClassPathResource("turkish-meals.json").getInputStream()) {
            List<CatalogSeed> seeds = objectMapper.readValue(in, new TypeReference<>() {
            });
            catalogRepository.saveAll(seeds.stream()
                    .map(s -> new CatalogItem(s.name(), s.category(), s.calories()))
                    .toList());
            log.info("Loaded {} Turkish catalog items from turkish-meals.json", seeds.size());
        }
    }
}
