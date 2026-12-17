package com.bookworm.order.repository;

import com.bookworm.order.entity.OrderItem;
import com.bookworm.order.entity.OrderStatus;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    /** Book ids ranked by quantity ordered since a date (only paid orders). */
    @Query("""
            select oi.book.id from OrderItem oi
            where oi.order.placedAt >= :since and oi.order.status in :statuses
            group by oi.book.id
            order by sum(oi.quantity) desc, oi.book.id
            """)
    List<Long> findTopBookIdsSince(@Param("since") OffsetDateTime since,
                                   @Param("statuses") Collection<OrderStatus> statuses, Pageable pageable);

    /** A user's purchased items with book, author and category loaded together. */
    @Query("""
            select oi from OrderItem oi
              join fetch oi.book b join fetch b.author join fetch b.category
            where oi.order.userId = :userId and oi.order.status in :statuses
            """)
    List<OrderItem> findPurchasedByUser(@Param("userId") Long userId,
                                        @Param("statuses") Collection<OrderStatus> statuses);
}
