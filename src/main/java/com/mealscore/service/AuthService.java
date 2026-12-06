package com.mealscore.service;

import com.mealscore.dto.AuthDtos.RegisterRequest;
import com.mealscore.dto.AuthDtos.UserResponse;
import com.mealscore.entity.Role;
import com.mealscore.entity.User;
import com.mealscore.exception.ApiException;
import com.mealscore.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Locale;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final String allowedEmailDomain;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, Clock clock,
                       @Value("${app.auth.allowed-email-domain:}") String allowedEmailDomain) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.allowedEmailDomain = allowedEmailDomain == null ? "" : allowedEmailDomain.trim().toLowerCase(Locale.ROOT);
    }

    public static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        if (!allowedEmailDomain.isEmpty()
                && !(email.endsWith("@" + allowedEmailDomain) || email.endsWith("." + allowedEmailDomain))) {
            throw ApiException.badRequest("Please use your university e-mail (ending with " + allowedEmailDomain + ")");
        }
        if (userRepository.existsByEmail(email)) {
            throw ApiException.conflict("This e-mail is already registered");
        }
        User user = new User(request.name().trim(), email, passwordEncoder.encode(request.password()),
                Role.USER, LocalDateTime.now(clock));
        return DtoMapper.toUser(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public UserResponse getUser(Long id) {
        return userRepository.findById(id)
                .map(DtoMapper::toUser)
                .orElseThrow(() -> ApiException.unauthorized("Please log in first"));
    }
}
