package com.mealscore.service;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.mealscore.dto.AdminDtos.ExternalMeal;
import com.mealscore.entity.MealCategory;
import com.mealscore.exception.ApiException;
import com.mealscore.util.TextUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Locale;

/**
 * Searches the public TheMealDB API (only from the backend, with Spring RestClient) and converts the
 * results into our own JSON format. The admin then saves the chosen meal with POST /api/admin/meals.
 */
@Service
public class ExternalMealService {

    private static final Logger log = LoggerFactory.getLogger(ExternalMealService.class);

    private final RestClient restClient;

    public ExternalMealService(RestClient.Builder builder,
                               @Value("${app.themealdb.base-url}") String baseUrl) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5_000);
        factory.setReadTimeout(8_000);
        this.restClient = builder.baseUrl(baseUrl).requestFactory(factory).build();
    }

    public List<ExternalMeal> search(String query) {
        String q = TextUtils.trimToNull(query);
        if (q == null || q.length() < 2) {
            throw ApiException.badRequest("Type at least 2 characters to search");
        }
        MealDbResponse response;
        try {
            response = restClient.get()
                    .uri(uri -> uri.path("/search.php").queryParam("s", q).build())
                    .retrieve()
                    .body(MealDbResponse.class);
        } catch (RestClientException ex) {
            log.warn("TheMealDB request failed: {}", ex.getMessage());
            throw new ApiException(HttpStatus.BAD_GATEWAY,
                    "TheMealDB is not reachable right now. Please try again later or add the meal manually.");
        }
        if (response == null || response.meals() == null) {
            return List.of();
        }
        return response.meals().stream()
                .limit(20)
                .map(m -> new ExternalMeal(m.idMeal(), m.strMeal(), guessCategory(m), m.strCategory(),
                        m.strArea(), m.strMealThumb(), shorten(m.strInstructions())))
                .toList();
    }

    static MealCategory guessCategory(MealDbMeal m) {
        String name = TextUtils.fold(m.strMeal());
        String category = m.strCategory() == null ? "" : m.strCategory().toLowerCase(Locale.ROOT);
        if (name.contains("soup") || name.contains("corba")) {
            return MealCategory.SOUP;
        }
        if (category.equals("dessert")) {
            return MealCategory.DESSERT;
        }
        if (category.equals("side") || category.equals("starter")) {
            return MealCategory.SIDE;
        }
        return MealCategory.MAIN;
    }

    private static String shorten(String text) {
        String t = TextUtils.trimToNull(text);
        if (t == null) {
            return null;
        }
        t = t.replaceAll("\\s+", " ");
        return t.length() <= 300 ? t : t.substring(0, 297) + "...";
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record MealDbResponse(List<MealDbMeal> meals) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record MealDbMeal(String idMeal, String strMeal, String strCategory, String strArea, String strMealThumb,
                      String strInstructions) {
    }
}
