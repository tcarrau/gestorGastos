package com.tomas.backend.dto;

import com.tomas.backend.model.User;

public record UserSummary(
    Long id,
    String name,
    String email
) {
    public static UserSummary from(User user) {
        return new UserSummary(
            user.getId(),
            user.getNombre(),
            user.getEmail()
        );
    }
}
