package com.mealscore.controller;

import com.mealscore.dto.RatingDtos.RatingResponse;
import com.mealscore.security.AppUserDetails;
import com.mealscore.service.RatingService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final RatingService ratingService;

    public UserController(RatingService ratingService) {
        this.ratingService = ratingService;
    }

    /** All ratings of the logged-in user (My Ratings page). */
    @GetMapping("/me/ratings")
    public List<RatingResponse> myRatings(@AuthenticationPrincipal AppUserDetails user) {
        return ratingService.listForUser(user.getId());
    }
}
