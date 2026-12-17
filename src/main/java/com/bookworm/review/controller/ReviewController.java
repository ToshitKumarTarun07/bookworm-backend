package com.bookworm.review.controller;

import com.bookworm.common.PageResponse;
import com.bookworm.review.dto.ReviewDto;
import com.bookworm.review.dto.ReviewRequest;
import com.bookworm.review.service.ReviewService;
import com.bookworm.security.AuthUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/books/{bookId}/reviews")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviews;

    @GetMapping
    public PageResponse<ReviewDto> list(@PathVariable Long bookId,
                                        @RequestParam(defaultValue = "0") int page,
                                        @RequestParam(defaultValue = "20") int size) {
        return reviews.list(bookId, page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewDto create(@AuthenticationPrincipal AuthUser auth, @PathVariable Long bookId,
                            @Valid @RequestBody ReviewRequest req) {
        return reviews.create(auth.getId(), bookId, req);
    }
}
