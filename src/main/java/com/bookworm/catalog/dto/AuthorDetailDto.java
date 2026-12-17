package com.bookworm.catalog.dto;

import java.util.List;

public record AuthorDetailDto(Long id, String name, String bio, String photoUrl, List<BookSummaryDto> books) {}
