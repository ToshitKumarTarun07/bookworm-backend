package com.bookworm.catalog.service;

import com.bookworm.catalog.entity.Book;
import com.bookworm.catalog.entity.BookFormat;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

public final class BookSpecifications {

    private BookSpecifications() {}

    public record Filter(String q, Long categoryId, Long authorId, Long publisherId, String language,
                         BookFormat format, BigDecimal minPrice, BigDecimal maxPrice) {}

    public static Specification<Book> from(Filter f) {
        return (root, query, cb) -> {
            // Fetch the to-one associations with the page query so mapping to DTOs triggers no extra queries.
            // (Skipped for the count query, where fetching is invalid.)
            if (query.getResultType() != Long.class && query.getResultType() != long.class) {
                root.fetch("author", JoinType.INNER);
                root.fetch("publisher", JoinType.INNER);
                root.fetch("category", JoinType.INNER);
            }
            List<Predicate> p = new ArrayList<>();
            if (f.q() != null && !f.q().isBlank()) {
                String like = "%" + f.q().trim().toLowerCase() + "%";
                var author = root.join("author", JoinType.INNER);
                p.add(cb.or(
                        cb.like(cb.lower(root.get("title")), like),
                        cb.like(cb.lower(author.get("name")), like),
                        cb.like(cb.lower(root.get("description")), like)));
            }
            if (f.categoryId() != null) p.add(cb.equal(root.get("category").get("id"), f.categoryId()));
            if (f.authorId() != null) p.add(cb.equal(root.get("author").get("id"), f.authorId()));
            if (f.publisherId() != null) p.add(cb.equal(root.get("publisher").get("id"), f.publisherId()));
            if (f.language() != null && !f.language().isBlank())
                p.add(cb.equal(cb.lower(root.get("language")), f.language().toLowerCase()));
            if (f.format() != null) p.add(cb.equal(root.get("format"), f.format()));
            if (f.minPrice() != null) p.add(cb.greaterThanOrEqualTo(root.get("price"), f.minPrice()));
            if (f.maxPrice() != null) p.add(cb.lessThanOrEqualTo(root.get("price"), f.maxPrice()));
            return cb.and(p.toArray(new Predicate[0]));
        };
    }
}
