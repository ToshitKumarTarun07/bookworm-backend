package com.bookworm.catalog.repository;

import com.bookworm.catalog.entity.Book;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookRepository extends JpaRepository<Book, Long>, JpaSpecificationExecutor<Book> {

    boolean existsByIsbn(String isbn);

    boolean existsByIsbnAndIdNot(String isbn, Long id);

    /** Detail page: author, publisher, category and tags in one query (no N+1). */
    @EntityGraph(attributePaths = {"author", "publisher", "category", "tags"})
    @Query("select b from Book b where b.id = :id")
    Optional<Book> findDetailById(@Param("id") Long id);

    /** Tags for a set of books in one query (used by recommendations). */
    @EntityGraph(attributePaths = {"tags"})
    @Query("select b from Book b where b.id in :ids")
    List<Book> findDetailsByIdIn(@Param("ids") Collection<Long> ids);

    @EntityGraph(attributePaths = {"author", "publisher", "category"})
    @Query("select b from Book b where b.id in :ids")
    List<Book> findAllWithRefsByIdIn(@Param("ids") Collection<Long> ids);

    @EntityGraph(attributePaths = {"author", "publisher", "category"})
    List<Book> findByAuthorIdOrderByTitleAsc(Long authorId);

    @EntityGraph(attributePaths = {"author", "publisher", "category"})
    List<Book> findByPublisherIdOrderByTitleAsc(Long publisherId);

    /**
     * Pessimistic write lock, ordered by id so concurrent checkouts always lock rows in the same
     * order (prevents deadlocks).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Book b where b.id in :ids order by b.id")
    List<Book> lockAllByIdIn(@Param("ids") Collection<Long> ids);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Book b where b.id = :id")
    Optional<Book> lockById(@Param("id") Long id);

    /** Same category or at least one shared tag, excluding the book itself. */
    @Query("""
            select distinct b from Book b
              join fetch b.author join fetch b.publisher join fetch b.category
              left join b.tags t
            where b.id <> :bookId
              and (b.category.id = :categoryId or t.id in :tagIds)
            order by b.copiesSold desc, b.id
            """)
    List<Book> findRelated(@Param("bookId") Long bookId, @Param("categoryId") Long categoryId,
                           @Param("tagIds") Collection<Long> tagIds, Pageable pageable);

    @Query(value = "select b from Book b join fetch b.author join fetch b.publisher join fetch b.category",
            countQuery = "select count(b) from Book b")
    List<Book> findTopWithRefs(Pageable pageable);

    /** Affinity candidates for recommendations, excluding already purchased books. */
    @Query("""
            select distinct b from Book b
              join fetch b.author join fetch b.publisher join fetch b.category
              left join b.tags t
            where b.id not in :excluded
              and (b.category.id in :categoryIds or b.author.id in :authorIds or t.id in :tagIds)
            order by b.copiesSold desc, b.avgRating desc, b.id
            """)
    List<Book> findRecommendationCandidates(@Param("excluded") Collection<Long> excluded,
                                            @Param("categoryIds") Collection<Long> categoryIds,
                                            @Param("authorIds") Collection<Long> authorIds,
                                            @Param("tagIds") Collection<Long> tagIds, Pageable pageable);

    @Query("""
            select b from Book b
              join fetch b.author join fetch b.publisher join fetch b.category
            where b.id not in :excluded
            order by b.copiesSold desc, b.avgRating desc, b.id
            """)
    List<Book> findBestsellersExcluding(@Param("excluded") Collection<Long> excluded, Pageable pageable);

    @Query("""
            select b from Book b
              join fetch b.author join fetch b.publisher join fetch b.category
            order by b.publishedDate desc, b.id desc
            """)
    List<Book> findNewLaunches(Pageable pageable);

    @Modifying
    @Query("update Book b set b.copiesSold = b.copiesSold + :qty where b.id = :id")
    void incrementCopiesSold(@Param("id") Long id, @Param("qty") int qty);

    @Modifying
    @Query("update Book b set b.copiesSold = case when b.copiesSold >= :qty then b.copiesSold - :qty else 0 end where b.id = :id")
    void decrementCopiesSold(@Param("id") Long id, @Param("qty") int qty);
}
