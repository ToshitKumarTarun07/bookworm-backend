package com.bookworm.user.dto;

public record AuthResponse(String accessToken, String tokenType, long expiresIn, UserDto user) {}
