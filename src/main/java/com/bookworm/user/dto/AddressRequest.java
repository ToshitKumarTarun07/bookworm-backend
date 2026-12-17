package com.bookworm.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AddressRequest(
        @NotBlank @Size(max = 100) String firstName,
        @NotBlank @Size(max = 100) String lastName,
        @NotBlank @Size(max = 255) String line1,
        @Size(max = 255) String line2,
        @Email @Size(max = 255) String email,
        @NotBlank @Size(max = 100) String city,
        @NotBlank @Size(max = 100) String state,
        @NotBlank @Pattern(regexp = "\\d{6}", message = "must be a 6-digit PIN code") String pinCode,
        @Size(max = 100) String country,
        @NotBlank @Pattern(regexp = "^\\+?[0-9 ]{7,20}$", message = "invalid phone number") String phone,
        boolean isDefault) {}
