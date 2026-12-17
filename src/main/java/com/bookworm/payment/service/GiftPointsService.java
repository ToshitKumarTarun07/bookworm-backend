package com.bookworm.payment.service;

import com.bookworm.payment.dto.GiftPointsDto;
import com.bookworm.payment.entity.GiftPointsEntry;
import com.bookworm.payment.repository.GiftPointsRepository;
import java.time.Clock;
import java.time.OffsetDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 1 point = INR 1. Balance is the sum of the append-only ledger. */
@Service
@RequiredArgsConstructor
public class GiftPointsService {

    private final GiftPointsRepository ledger;
    private final Clock clock;

    @Transactional(readOnly = true)
    public int balance(Long userId) {
        return ledger.balance(userId);
    }

    @Transactional(readOnly = true)
    public GiftPointsDto summary(Long userId) {
        var entries = ledger.findByUserIdOrderByCreatedAtDescIdDesc(userId, PageRequest.of(0, 100)).stream()
                .map(e -> new GiftPointsDto.Entry(e.getId(), e.getOrderId(), e.getPoints(), e.getType().name(),
                        e.getNote(), e.getCreatedAt()))
                .toList();
        return new GiftPointsDto(ledger.balance(userId), entries);
    }

    /** Appends a ledger row; points are signed (negative = deduction). Joins the caller's transaction. */
    @Transactional
    public void record(Long userId, Long orderId, int points, GiftPointsEntry.Type type, String note) {
        if (points == 0) return;
        GiftPointsEntry e = new GiftPointsEntry();
        e.setUserId(userId);
        e.setOrderId(orderId);
        e.setPoints(points);
        e.setType(type);
        e.setNote(note);
        e.setCreatedAt(OffsetDateTime.now(clock));
        ledger.save(e);
    }
}
