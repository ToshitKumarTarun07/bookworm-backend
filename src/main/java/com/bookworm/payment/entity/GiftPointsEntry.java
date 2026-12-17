package com.bookworm.payment.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "gift_points_ledger")
@Getter
@Setter
@NoArgsConstructor
public class GiftPointsEntry {
    public enum Type { EARNED, REDEEMED, REVERSED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "order_id")
    private Long orderId;

    /** Positive adds to balance, negative subtracts. */
    @Column(nullable = false)
    private int points;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Type type;

    private String note;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;
}
