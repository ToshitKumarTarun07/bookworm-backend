package com.bookworm.review.dto;

import java.time.OffsetDateTime;

public record ReviewDto(
        Long id, Long bookId, Long userId, String reviewerName, int rating, String comment,
        OffsetDateTime createdAt) {}
