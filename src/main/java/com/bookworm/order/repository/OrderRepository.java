package com.bookworm.order.repository;

import com.bookworm.order.entity.Order;
import com.bookworm.order.entity.OrderStatus;
import jakarta.persistence.LockModeType;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<Order, Long> {

    /** Row lock so concurrent pay/cancel calls on one order are serialised. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Order o where o.id = :id")
    Optional<Order> findByIdForUpdate(@Param("id") Long id);

    @Query("select o from Order o left join fetch o.items i left join fetch i.book b left join fetch b.author where o.id = :id")
    Optional<Order> findDetailById(@Param("id") Long id);

    /** Step 1 of history paging: page only the order rows. */
    Page<Order> findByUserId(Long userId, Pageable pageable);

    /** Step 2: load items and books for that page in one query. */
    @Query("select distinct o from Order o left join fetch o.items i left join fetch i.book where o.id in :ids")
    List<Order> findAllWithItemsByIdIn(@Param("ids") Collection<Long> ids);

    @Query("select o.id from Order o where o.status = :status and o.placedAt < :cutoff")
    List<Long> findIdsByStatusAndPlacedAtBefore(@Param("status") OrderStatus status,
                                                @Param("cutoff") OffsetDateTime cutoff);
}
