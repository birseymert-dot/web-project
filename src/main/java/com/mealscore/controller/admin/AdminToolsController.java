package com.mealscore.controller.admin;

import com.mealscore.dto.AdminDtos.CatalogSuggestion;
import com.mealscore.dto.AdminDtos.ExternalMeal;
import com.mealscore.dto.AdminDtos.Stats;
import com.mealscore.dto.RatingDtos.AdminComment;
import com.mealscore.service.CatalogService;
import com.mealscore.service.ExternalMealService;
import com.mealscore.service.RatingService;
import com.mealscore.service.StatsService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Catalog autocomplete, comment moderation, TheMealDB search and statistics (ADMIN only). */
@RestController
@RequestMapping("/api/admin")
public class AdminToolsController {

    private final CatalogService catalogService;
    private final RatingService ratingService;
    private final ExternalMealService externalMealService;
    private final StatsService statsService;

    public AdminToolsController(CatalogService catalogService, RatingService ratingService,
                                ExternalMealService externalMealService, StatsService statsService) {
        this.catalogService = catalogService;
        this.ratingService = ratingService;
        this.externalMealService = externalMealService;
        this.statsService = statsService;
    }

    /** Autocomplete from the Turkish meal catalog, e.g. ?q=merc */
    @GetMapping("/catalog/search")
    public List<CatalogSuggestion> catalogSearch(@RequestParam(defaultValue = "") String q,
                                                 @RequestParam(defaultValue = "10") int limit) {
        return catalogService.search(q, limit);
    }

    /** All ratings of all users, newest first (the admin "All Ratings" page). */
    @GetMapping("/ratings")
    public List<AdminComment> ratings(@RequestParam(defaultValue = "500") int limit) {
        return ratingService.latestRatings(limit);
    }

    /** Latest comments for moderation. */
    @GetMapping("/comments")
    public List<AdminComment> comments(@RequestParam(defaultValue = "50") int limit) {
        return ratingService.latestComments(limit);
    }

    /** Removes the comment text of a rating (the star score is kept). */
    @DeleteMapping("/comments/{ratingId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteComment(@PathVariable Long ratingId) {
        ratingService.deleteComment(ratingId);
    }

    /** Search TheMealDB through our backend, e.g. ?q=lentil */
    @GetMapping("/external-meals")
    public List<ExternalMeal> externalMeals(@RequestParam(defaultValue = "") String q) {
        return externalMealService.search(q);
    }

    /** Dashboard data: totals, weekly averages, ratings per category, top / worst meals. */
    @GetMapping("/stats")
    public Stats stats(@RequestParam(defaultValue = "8") int weeks) {
        return statsService.stats(weeks);
    }
}
