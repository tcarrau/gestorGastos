package com.tomas.backend.dto;

import com.tomas.backend.model.User;

import java.time.Instant;

public record UserResponse(
    Long id,
    String name,
    String email,
    Instant createdAt
) {
    public static UserResponse from(User user) {
        return new UserResponse(
            user.getId(),
            user.getNombre(),
            user.getEmail(),
            user.getFechaCreacion()
        );
    }
}
