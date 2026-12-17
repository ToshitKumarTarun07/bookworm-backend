package com.bookworm.catalog.dto;

import com.bookworm.catalog.entity.BookFormat;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

public record BookRequest(
        @NotBlank @Size(max = 20) String isbn,
        @NotBlank @Size(max = 255) String title,
        @Size(max = 500) String description,
        String about,
        @Size(max = 500) String coverImageUrl,
        @Size(max = 500) String backCoverImageUrl,
        @Size(max = 50) String language,
        @NotNull BookFormat format,
        @NotNull @DecimalMin("0.00") BigDecimal price,
        @Min(0) int stock,
        @NotNull LocalDate publishedDate,
        @Min(0) Integer deliveryDays,
        @NotNull Long categoryId,
        @NotNull Long authorId,
        @NotNull Long publisherId,
        Set<String> tags) {}
