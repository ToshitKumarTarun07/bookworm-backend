package com.bookworm.payment.repository;

import com.bookworm.payment.entity.GiftPointsEntry;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface GiftPointsRepository extends JpaRepository<GiftPointsEntry, Long> {

    @Query("select coalesce(sum(g.points), 0) from GiftPointsEntry g where g.userId = :userId")
    int balance(@Param("userId") Long userId);

    List<GiftPointsEntry> findByUserIdOrderByCreatedAtDescIdDesc(Long userId, Pageable pageable);

    List<GiftPointsEntry> findByOrderIdAndType(Long orderId, GiftPointsEntry.Type type);
}
