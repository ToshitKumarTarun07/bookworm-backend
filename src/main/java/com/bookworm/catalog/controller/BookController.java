package com.bookworm.catalog.controller;

import com.bookworm.catalog.dto.BookDetailDto;
import com.bookworm.catalog.dto.BookRequest;
import com.bookworm.catalog.dto.BookSummaryDto;
import com.bookworm.catalog.dto.StockUpdateRequest;
import com.bookworm.catalog.entity.BookFormat;
import com.bookworm.catalog.service.BookService;
import com.bookworm.catalog.service.BookSpecifications;
import com.bookworm.common.PageResponse;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/books")
@RequiredArgsConstructor
public class BookController {

    private final BookService books;

    @GetMapping
    public PageResponse<BookSummaryDto> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long authorId,
            @RequestParam(required = false) Long publisherId,
            @RequestParam(required = false) String language,
            @RequestParam(required = false) BookFormat format,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(defaultValue = "relevance") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var filter = new BookSpecifications.Filter(q, categoryId, authorId, publisherId, language, format,
                minPrice, maxPrice);
        return books.search(filter, sort, page, size);
    }

    @GetMapping("/sections/bestsellers")
    public List<BookSummaryDto> bestsellers() {
        return books.bestsellers();
    }

    @GetMapping("/sections/new-launches")
    public List<BookSummaryDto> newLaunches() {
        return books.newLaunches();
    }

    @GetMapping("/{id}")
    public BookDetailDto get(@PathVariable Long id) {
        return books.get(id);
    }

    @GetMapping("/{id}/related")
    public List<BookSummaryDto> related(@PathVariable Long id) {
        return books.related(id);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public BookDetailDto create(@Valid @RequestBody BookRequest req) {
        return books.create(req);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public BookDetailDto update(@PathVariable Long id, @Valid @RequestBody BookRequest req) {
        return books.update(id, req);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        books.delete(id);
    }

    @PatchMapping("/{id}/stock")
    @PreAuthorize("hasRole('ADMIN')")
    public BookDetailDto stock(@PathVariable Long id, @Valid @RequestBody StockUpdateRequest req) {
        return books.updateStock(id, req.stock());
    }
}
