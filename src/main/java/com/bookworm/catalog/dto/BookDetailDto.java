package com.bookworm.catalog.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record BookDetailDto(
        Long id, String isbn, String title, String description, String about, String coverImageUrl,
        String backCoverImageUrl, String language, String format, BigDecimal price, int stock,
        LocalDate publishedDate, AuthorSummary author, PublisherDto publisher, Long categoryId,
        String categoryName, List<String> tags, BigDecimal avgRating, int ratingCount, int copiesSold,
        LocalDate estimatedDeliveryDate) {

    public record AuthorSummary(Long id, String name, String bio, String photoUrl) {}
}
