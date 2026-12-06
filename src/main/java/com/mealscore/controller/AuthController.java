package com.mealscore.controller;

import com.mealscore.dto.AuthDtos.LoginRequest;
import com.mealscore.dto.AuthDtos.RegisterRequest;
import com.mealscore.dto.AuthDtos.UserResponse;
import com.mealscore.exception.ApiException;
import com.mealscore.security.AppUserDetails;
import com.mealscore.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.*;

/**
 * Register / login with a session cookie. Logout is POST /api/auth/logout (handled by Spring Security).
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;

    public AuthController(AuthService authService, AuthenticationManager authenticationManager,
                          SecurityContextRepository securityContextRepository) {
        this.authService = authService;
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
    }

    /** Creates a USER account and logs the new user in immediately. */
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest body,
                                 HttpServletRequest request, HttpServletResponse response) {
        UserResponse user = authService.register(body);
        logIn(body.email(), body.password(), request, response);
        return user;
    }

    @PostMapping("/login")
    public UserResponse login(@Valid @RequestBody LoginRequest body,
                              HttpServletRequest request, HttpServletResponse response) {
        Authentication auth = logIn(body.email(), body.password(), request, response);
        return authService.getUser(((AppUserDetails) auth.getPrincipal()).getId());
    }

    /** The logged-in user and role (401 when not logged in). */
    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal AppUserDetails principal) {
        if (principal == null) {
            throw ApiException.unauthorized("Please log in first");
        }
        return authService.getUser(principal.getId());
    }

    private Authentication logIn(String email, String password,
                                 HttpServletRequest request, HttpServletResponse response) {
        Authentication auth = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(AuthService.normalizeEmail(email), password));
        if (request.getSession(false) != null) {
            request.changeSessionId();   // protection against session fixation
        }
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);
        return auth;
    }
}
