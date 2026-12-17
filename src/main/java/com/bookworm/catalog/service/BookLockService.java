package com.bookworm.catalog.service;

import com.bookworm.catalog.entity.Book;
import com.bookworm.catalog.repository.BookRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeSet;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Locks book rows with SELECT ... FOR UPDATE, always in ascending id order so two checkouts that share
 * books can never deadlock, then refreshes the entities. The refresh matters: an entity that was already
 * loaded earlier in the same transaction (e.g. via the cart) would otherwise keep its stale stock value.
 */
@Component
@RequiredArgsConstructor
public class BookLockService {

    @PersistenceContext
    private EntityManager em;

    private final BookRepository books;

    @Transactional(propagation = Propagation.MANDATORY)
    public Map<Long, Book> lockAndRefresh(Collection<Long> bookIds) {
        Map<Long, Book> result = new LinkedHashMap<>();
        if (bookIds.isEmpty()) return result;
        for (Book b : books.lockAllByIdIn(new TreeSet<>(bookIds))) {
            em.refresh(b);
            result.put(b.getId(), b);
        }
        return result;
    }
}
