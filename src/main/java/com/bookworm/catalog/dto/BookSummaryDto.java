package com.bookworm.catalog.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Card shown on catalogue / home / related reads. */
public record BookSummaryDto(
        Long id, String isbn, String title, String description, String coverImageUrl, String language,
        String format, BigDecimal price, Long authorId, String authorName, Long publisherId,
        String publisherName, Long categoryId, String categoryName, List<String> tags,
        BigDecimal avgRating, int copiesSold, boolean inStock, LocalDate estimatedDeliveryDate) {}
