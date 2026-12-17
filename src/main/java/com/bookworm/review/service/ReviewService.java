package com.bookworm.review.service;

import com.bookworm.catalog.entity.Book;
import com.bookworm.catalog.repository.BookRepository;
import com.bookworm.common.ApiException;
import com.bookworm.common.PageResponse;
import com.bookworm.review.dto.ReviewDto;
import com.bookworm.review.dto.ReviewRequest;
import com.bookworm.review.entity.Review;
import com.bookworm.review.repository.ReviewRepository;
import com.bookworm.user.entity.User;
import com.bookworm.user.repository.UserRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.OffsetDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewRepository reviews;
    private final BookRepository books;
    private final UserRepository users;
    private final Clock clock;

    @Transactional(readOnly = true)
    public PageResponse<ReviewDto> list(Long bookId, int page, int size) {
        if (!books.existsById(bookId)) {
            throw ApiException.notFound("BOOK_NOT_FOUND", "Book " + bookId + " not found");
        }
        var result = reviews.findByBookId(bookId, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100)));
        return new PageResponse<>(result.getContent(), result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }

    @Transactional
    public ReviewDto create(Long userId, Long bookId, ReviewRequest req) {
        // Lock the book row so concurrent reviews recompute the average consistently.
        Book book = books.lockById(bookId)
                .orElseThrow(() -> ApiException.notFound("BOOK_NOT_FOUND", "Book " + bookId + " not found"));
        if (reviews.existsByUserIdAndBookId(userId, bookId)) {
            throw duplicate();
        }
        Review r = new Review();
        r.setBookId(bookId);
        r.setUserId(userId);
        r.setRating(req.rating());
        r.setComment(req.comment());
        r.setCreatedAt(OffsetDateTime.now(clock));
        try {
            reviews.saveAndFlush(r);
        } catch (DataIntegrityViolationException e) {
            throw duplicate();
        }
        BigDecimal avg = reviews.averageRating(bookId).setScale(2, RoundingMode.HALF_UP);
        book.setAvgRating(avg);
        book.setRatingCount((int) reviews.countByBookId(bookId));
        User u = users.getReferenceById(userId);
        return new ReviewDto(r.getId(), bookId, userId, u.getFirstName() + " " + u.getLastName(), r.getRating(),
                r.getComment(), r.getCreatedAt());
    }

    private ApiException duplicate() {
        return ApiException.conflict("DUPLICATE_REVIEW", "You have already reviewed this book");
    }
}
