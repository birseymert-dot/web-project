package com.mealscore.service;

import com.mealscore.dto.AdminDtos.CatalogSuggestion;
import com.mealscore.entity.CatalogItem;
import com.mealscore.repository.CatalogItemRepository;
import com.mealscore.util.TextUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

/** Autocomplete over the Turkish meal catalog (~130 dishes). */
@Service
@Transactional(readOnly = true)
public class CatalogService {

    private final CatalogItemRepository catalogItemRepository;

    public CatalogService(CatalogItemRepository catalogItemRepository) {
        this.catalogItemRepository = catalogItemRepository;
    }

    /**
     * Case and Turkish-letter insensitive search ("merc" finds "Mercimek Çorbası").
     * Names that start with the query come first, then names where a word starts with it, then the rest.
     */
    public List<CatalogSuggestion> search(String query, int limit) {
        String q = TextUtils.fold(query);
        if (q.isEmpty()) {
            return List.of();
        }
        int size = Math.max(1, Math.min(limit, 30));
        return catalogItemRepository.findAll().stream()
                .filter(item -> TextUtils.fold(item.getName()).contains(q))
                .sorted(Comparator.<CatalogItem>comparingInt(item -> rank(TextUtils.fold(item.getName()), q))
                        .thenComparing(CatalogItem::getName))
                .limit(size)
                .map(item -> new CatalogSuggestion(item.getId(), item.getName(), item.getCategory(),
                        item.getCalories()))
                .toList();
    }

    private static int rank(String name, String q) {
        if (name.startsWith(q)) {
            return 0;
        }
        if (name.contains(" " + q)) {
            return 1;
        }
        return 2;
    }
}
