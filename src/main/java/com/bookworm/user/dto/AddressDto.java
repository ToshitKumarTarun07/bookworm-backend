package com.bookworm.user.dto;

public record AddressDto(
        Long id, String firstName, String lastName, String line1, String line2, String email, String city,
        String state, String pinCode, String country, String phone, boolean isDefault) {}
