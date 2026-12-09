package com.tomas.backend.dto;

public record AuthResponse(
    String token,
    UserResponse user
) {}
