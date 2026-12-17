package com.bookworm.catalog.service;

import com.bookworm.catalog.dto.BookDetailDto;
import com.bookworm.catalog.dto.BookRequest;
import com.bookworm.catalog.dto.BookSummaryDto;
import com.bookworm.catalog.entity.Book;
import com.bookworm.catalog.entity.Tag;
import com.bookworm.catalog.mapper.BookMapper;
import com.bookworm.catalog.repository.AuthorRepository;
import com.bookworm.catalog.repository.BookRepository;
import com.bookworm.catalog.repository.CategoryRepository;
import com.bookworm.catalog.repository.PublisherRepository;
import com.bookworm.catalog.repository.TagRepository;
import com.bookworm.common.ApiException;
import com.bookworm.common.PageResponse;
import com.bookworm.order.entity.OrderStatus;
import com.bookworm.order.repository.OrderItemRepository;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BookService {

    private static final int RELATED_LIMIT = 6;
    private static final int SECTION_LIMIT = 10;
    private static final Set<OrderStatus> PAID =
            Set.of(OrderStatus.CONFIRMED, OrderStatus.SHIPPED, OrderStatus.DELIVERED);

    private final BookRepository books;
    private final CategoryRepository categories;
    private final AuthorRepository authors;
    private final PublisherRepository publishers;
    private final TagRepository tags;
    private final OrderItemRepository orderItems;
    private final BookMapper mapper;
    private final Clock clock;

    @Transactional(readOnly = true)
    public PageResponse<BookSummaryDto> search(BookSpecifications.Filter filter, String sort, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), sortOf(sort, filter));
        Page<Book> result = books.findAll(BookSpecifications.from(filter), pageable);
        return PageResponse.from(result, mapper::toSummary);
    }

    @Transactional(readOnly = true)
    public BookDetailDto get(Long id) {
        return mapper.toDetail(books.findDetailById(id).orElseThrow(() -> notFound(id)));
    }

    @Transactional(readOnly = true)
    public List<BookSummaryDto> related(Long id) {
        Book book = books.findDetailById(id).orElseThrow(() -> notFound(id));
        // IN () with an empty list is invalid SQL on some dialects; use a sentinel id.
        List<Long> tagIds = book.getTags().isEmpty() ? List.of(-1L) : book.getTags().stream().map(Tag::getId).toList();
        return books.findRelated(id, book.getCategory().getId(), tagIds, PageRequest.of(0, RELATED_LIMIT))
                .stream().map(mapper::toSummary).toList();
    }

    /**
     * Bestsellers = most units ordered in the last 30 days. If fewer than 10 books sold recently, the list is
     * topped up with all-time copiesSold leaders so the home-page section is never nearly empty.
     */
    @Transactional(readOnly = true)
    public List<BookSummaryDto> bestsellers() {
        OffsetDateTime since = OffsetDateTime.now(clock).minusDays(30);
        List<Long> ids = orderItems.findTopBookIdsSince(since, PAID, PageRequest.of(0, SECTION_LIMIT));
        List<Book> result = new java.util.ArrayList<>();
        if (!ids.isEmpty()) {
            Map<Long, Book> byId = new LinkedHashMap<>();
            books.findAllWithRefsByIdIn(ids).forEach(b -> byId.put(b.getId(), b));
            ids.forEach(id -> result.add(byId.get(id)));
        }
        if (result.size() < SECTION_LIMIT) {
            List<Long> exclude = ids.isEmpty() ? List.of(-1L) : ids;
            result.addAll(books.findBestsellersExcluding(exclude, PageRequest.of(0, SECTION_LIMIT - result.size())));
        }
        return result.stream().map(mapper::toSummary).toList();
    }

    @Transactional(readOnly = true)
    public List<BookSummaryDto> newLaunches() {
        return books.findNewLaunches(PageRequest.of(0, SECTION_LIMIT)).stream().map(mapper::toSummary).toList();
    }

    @Transactional
    public BookDetailDto create(BookRequest req) {
        if (books.existsByIsbn(req.isbn())) {
            throw ApiException.conflict("DUPLICATE_ISBN", "A book with this ISBN already exists");
        }
        Book b = new Book();
        apply(b, req);
        return mapper.toDetail(books.findDetailById(books.save(b).getId()).orElseThrow());
    }

    @Transactional
    public BookDetailDto update(Long id, BookRequest req) {
        Book b = books.findById(id).orElseThrow(() -> notFound(id));
        if (books.existsByIsbnAndIdNot(req.isbn(), id)) {
            throw ApiException.conflict("DUPLICATE_ISBN", "A book with this ISBN already exists");
        }
        apply(b, req);
        books.save(b);
        return mapper.toDetail(books.findDetailById(id).orElseThrow());
    }

    @Transactional
    public void delete(Long id) {
        Book b = books.findById(id).orElseThrow(() -> notFound(id));
        try {
            books.delete(b);
            books.flush();
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            throw ApiException.conflict("BOOK_IN_USE", "Book is referenced by orders or carts and cannot be deleted");
        }
    }

    @Transactional
    public BookDetailDto updateStock(Long id, int stock) {
        Book b = books.lockById(id).orElseThrow(() -> notFound(id));
        b.setStock(stock);
        return mapper.toDetail(books.findDetailById(id).orElseThrow());
    }

    private void apply(Book b, BookRequest r) {
        b.setIsbn(r.isbn());
        b.setTitle(r.title());
        b.setDescription(r.description());
        b.setAbout(r.about());
        b.setCoverImageUrl(r.coverImageUrl());
        b.setBackCoverImageUrl(r.backCoverImageUrl());
        b.setLanguage(r.language() == null || r.language().isBlank() ? "English" : r.language());
        b.setFormat(r.format());
        b.setPrice(r.price());
        b.setStock(r.stock());
        b.setPublishedDate(r.publishedDate());
        b.setDeliveryDays(r.deliveryDays() == null ? 3 : r.deliveryDays());
        b.setCategory(categories.findById(r.categoryId())
                .orElseThrow(() -> ApiException.unprocessable("CATEGORY_NOT_FOUND", "Category not found")));
        b.setAuthor(authors.findById(r.authorId())
                .orElseThrow(() -> ApiException.unprocessable("AUTHOR_NOT_FOUND", "Author not found")));
        b.setPublisher(publishers.findById(r.publisherId())
                .orElseThrow(() -> ApiException.unprocessable("PUBLISHER_NOT_FOUND", "Publisher not found")));
        Set<Tag> resolved = new HashSet<>();
        if (r.tags() != null && !r.tags().isEmpty()) {
            resolved.addAll(tags.findByNameIn(r.tags()));
            Set<String> found = new HashSet<>();
            resolved.forEach(t -> found.add(t.getName()));
            for (String name : r.tags()) {
                if (!found.contains(name)) {
                    Tag t = new Tag();
                    t.setName(name);
                    resolved.add(tags.save(t));
                }
            }
        }
        b.setTags(resolved);
    }

    private Sort sortOf(String sort, BookSpecifications.Filter f) {
        String s = sort == null ? "relevance" : sort.toLowerCase();
        return switch (s) {
            case "price_asc" -> Sort.by("price").ascending().and(Sort.by("id"));
            case "price_desc" -> Sort.by("price").descending().and(Sort.by("id"));
            case "newest" -> Sort.by("publishedDate").descending().and(Sort.by("id"));
            case "bestselling" -> Sort.by("copiesSold").descending().and(Sort.by("id"));
            case "rating" -> Sort.by("avgRating").descending().and(Sort.by("ratingCount").descending()).and(Sort.by("id"));
            case "relevance" -> (f.q() == null || f.q().isBlank())
                    ? Sort.by("copiesSold").descending().and(Sort.by("id"))
                    : Sort.by("title").ascending().and(Sort.by("id"));
            default -> throw ApiException.badRequest("INVALID_SORT",
                    "sort must be one of relevance, price_asc, price_desc, newest, bestselling, rating");
        };
    }

    private ApiException notFound(Long id) {
        return ApiException.notFound("BOOK_NOT_FOUND", "Book " + id + " not found");
    }
}
