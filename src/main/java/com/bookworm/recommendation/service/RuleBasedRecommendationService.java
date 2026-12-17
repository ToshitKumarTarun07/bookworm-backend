package com.bookworm.recommendation.service;

import com.bookworm.catalog.dto.BookSummaryDto;
import com.bookworm.catalog.entity.Book;
import com.bookworm.catalog.entity.Tag;
import com.bookworm.catalog.mapper.BookMapper;
import com.bookworm.catalog.repository.BookRepository;
import com.bookworm.order.entity.OrderItem;
import com.bookworm.order.entity.OrderStatus;
import com.bookworm.order.repository.OrderItemRepository;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Rule-based recommendations: take the categories, authors and tags the user bought, find unpurchased books
 * sharing any of them, rank by copiesSold then rating. Guests and users with no paid orders get bestsellers.
 */
@Service
@RequiredArgsConstructor
public class RuleBasedRecommendationService implements RecommendationService {

    static final int LIMIT = 10;
    private static final Set<OrderStatus> PURCHASED =
            Set.of(OrderStatus.CONFIRMED, OrderStatus.SHIPPED, OrderStatus.DELIVERED);

    private final OrderItemRepository orderItems;
    private final BookRepository books;
    private final BookMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public List<BookSummaryDto> recommend(Long userId) {
        Pageable top = PageRequest.of(0, LIMIT);
        if (userId == null) return bestsellers(List.of(-1L), top);

        List<OrderItem> bought = orderItems.findPurchasedByUser(userId, PURCHASED);
        if (bought.isEmpty()) return bestsellers(List.of(-1L), top);

        Set<Long> purchasedIds = new HashSet<>();
        Set<Long> categoryIds = new HashSet<>();
        Set<Long> authorIds = new HashSet<>();
        for (OrderItem oi : bought) {
            Book b = oi.getBook();
            purchasedIds.add(b.getId());
            categoryIds.add(b.getCategory().getId());
            authorIds.add(b.getAuthor().getId());
        }
        // Tags are lazy; load them for just the purchased books in one query rather than one per book.
        Set<Long> tagIds = books.findDetailsByIdIn(purchasedIds).stream()
                .flatMap(b -> b.getTags().stream()).map(Tag::getId).collect(Collectors.toSet());

        List<Book> picks = books.findRecommendationCandidates(purchasedIds, nonEmpty(categoryIds),
                nonEmpty(authorIds), nonEmpty(tagIds), top);
        if (picks.size() < LIMIT) {
            // Top up with bestsellers the user has not bought, without duplicating picks.
            Set<Long> exclude = new HashSet<>(purchasedIds);
            picks.forEach(b -> exclude.add(b.getId()));
            List<Book> filler = books.findBestsellersExcluding(exclude, PageRequest.of(0, LIMIT - picks.size()));
            picks = new java.util.ArrayList<>(picks);
            picks.addAll(filler);
        }
        return picks.stream().map(mapper::toSummary).toList();
    }

    private List<BookSummaryDto> bestsellers(Collection<Long> excluded, Pageable top) {
        return books.findBestsellersExcluding(excluded, top).stream().map(mapper::toSummary).toList();
    }

    private static Collection<Long> nonEmpty(Collection<Long> ids) {
        return ids.isEmpty() ? List.of(-1L) : ids;
    }
}
