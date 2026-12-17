package com.bookworm.wishlist.service;

import com.bookworm.catalog.dto.BookSummaryDto;
import com.bookworm.catalog.entity.Book;
import com.bookworm.catalog.mapper.BookMapper;
import com.bookworm.catalog.repository.BookRepository;
import com.bookworm.common.ApiException;
import com.bookworm.wishlist.entity.WishlistItem;
import com.bookworm.wishlist.repository.WishlistRepository;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class WishlistService {

    private final WishlistRepository wishlist;
    private final BookRepository books;
    private final BookMapper mapper;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<BookSummaryDto> list(Long userId) {
        List<WishlistItem> items = wishlist.findByUserIdOrderByAddedAtDesc(userId);
        if (items.isEmpty()) return List.of();
        // One query for every book in the wishlist.
        Map<Long, Book> byId = new HashMap<>();
        books.findAllWithRefsByIdIn(items.stream().map(WishlistItem::getBookId).toList())
                .forEach(b -> byId.put(b.getId(), b));
        return items.stream().map(i -> byId.get(i.getBookId())).filter(b -> b != null).map(mapper::toSummary).toList();
    }

    /** Idempotent: adding a book that is already wishlisted is a no-op. */
    @Transactional
    public void add(Long userId, Long bookId) {
        if (!books.existsById(bookId)) {
            throw ApiException.notFound("BOOK_NOT_FOUND", "Book " + bookId + " not found");
        }
        if (wishlist.findByUserIdAndBookId(userId, bookId).isPresent()) return;
        WishlistItem w = new WishlistItem();
        w.setUserId(userId);
        w.setBookId(bookId);
        w.setAddedAt(OffsetDateTime.now(clock));
        try {
            wishlist.saveAndFlush(w);
        } catch (DataIntegrityViolationException ignored) {
            // concurrent duplicate add: already present
        }
    }

    @Transactional
    public void remove(Long userId, Long bookId) {
        wishlist.deleteByUserIdAndBookId(userId, bookId);
    }
}
