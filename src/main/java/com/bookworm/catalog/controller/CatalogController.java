package com.bookworm.catalog.controller;

import com.bookworm.catalog.dto.AuthorDetailDto;
import com.bookworm.catalog.dto.AuthorDto;
import com.bookworm.catalog.dto.BookSummaryDto;
import com.bookworm.catalog.dto.CategoryDto;
import com.bookworm.catalog.dto.PublisherDto;
import com.bookworm.catalog.service.CatalogService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class CatalogController {

    private final CatalogService catalog;

    @GetMapping("/categories")
    public List<CategoryDto> categories() {
        return catalog.categories();
    }

    @GetMapping("/authors")
    public List<AuthorDto> authors() {
        return catalog.authors();
    }

    @GetMapping("/authors/{id}")
    public AuthorDetailDto author(@PathVariable Long id) {
        return catalog.author(id);
    }

    @GetMapping("/publishers")
    public List<PublisherDto> publishers() {
        return catalog.publishers();
    }

    @GetMapping("/publishers/{id}/books")
    public List<BookSummaryDto> publisherBooks(@PathVariable Long id) {
        return catalog.publisherBooks(id);
    }
}
