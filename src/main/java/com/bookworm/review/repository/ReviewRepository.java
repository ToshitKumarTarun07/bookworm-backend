package com.bookworm.review.repository;

import com.bookworm.review.dto.ReviewDto;
import com.bookworm.review.entity.Review;
import java.math.BigDecimal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    boolean existsByUserIdAndBookId(Long userId, Long bookId);

    /** Reviewer name joined in the same query, so no per-review user lookup. */
    @Query(value = """
            select new com.bookworm.review.dto.ReviewDto(r.id, r.bookId, r.userId,
                   concat(u.firstName, ' ', u.lastName), r.rating, r.comment, r.createdAt)
            from Review r join User u on u.id = r.userId
            where r.bookId = :bookId
            order by r.createdAt desc, r.id desc
            """,
            countQuery = "select count(r) from Review r where r.bookId = :bookId")
    Page<ReviewDto> findByBookId(@Param("bookId") Long bookId, Pageable pageable);

    @Query("select coalesce(avg(r.rating), 0) from Review r where r.bookId = :bookId")
    BigDecimal averageRating(@Param("bookId") Long bookId);

    long countByBookId(Long bookId);
}
