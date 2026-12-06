package com.mealscore.controller;

import com.mealscore.dto.RatingDtos.RatingResult;
import com.mealscore.dto.RatingDtos.RatingUpdateRequest;
import com.mealscore.security.AppUserDetails;
import com.mealscore.service.RatingService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ratings")
public class RatingController {

    private final RatingService ratingService;

    public RatingController(RatingService ratingService) {
        this.ratingService = ratingService;
    }

    /** Edit own rating. */
    @PutMapping("/{id}")
    public RatingResult update(@PathVariable Long id, @Valid @RequestBody RatingUpdateRequest body,
                               @AuthenticationPrincipal AppUserDetails user) {
        return ratingService.update(id, body, user);
    }

    /** Delete own rating (admins can delete any rating). Returns the updated scores. */
    @DeleteMapping("/{id}")
    public RatingResult delete(@PathVariable Long id, @AuthenticationPrincipal AppUserDetails user) {
        return ratingService.delete(id, user);
    }
}
