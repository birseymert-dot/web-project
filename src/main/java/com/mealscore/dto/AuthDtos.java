package com.mealscore.dto;

import com.mealscore.entity.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record RegisterRequest(
            @NotBlank(message = "Name is required")
            @Size(max = 100, message = "Name can be at most 100 characters")
            String name,

            @NotBlank(message = "E-mail is required")
            @Email(message = "E-mail is not valid")
            @Size(max = 150, message = "E-mail can be at most 150 characters")
            String email,

            @NotBlank(message = "Password is required")
            @Size(min = 8, max = 72, message = "Password must be 8-72 characters")
            String password) {
    }

    public record LoginRequest(
            @NotBlank(message = "E-mail is required") String email,
            @NotBlank(message = "Password is required") String password) {
    }

    public record UserResponse(Long id, String name, String email, Role role, LocalDateTime createdAt) {
    }

    public record MessageResponse(String message) {
    }
}
