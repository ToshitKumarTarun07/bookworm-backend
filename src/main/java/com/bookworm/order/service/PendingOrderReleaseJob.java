package com.bookworm.order.service;

import com.bookworm.config.AppProperties;
import com.bookworm.order.entity.OrderStatus;
import com.bookworm.order.repository.OrderRepository;
import java.time.Clock;
import java.time.OffsetDateTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Releases unpaid orders older than the configured window (30 min) and puts their stock back. */
@Slf4j
@Component
@RequiredArgsConstructor
public class PendingOrderReleaseJob {

    private final OrderRepository orders;
    private final CancellationService cancellation;
    private final AppProperties props;
    private final Clock clock;

    @Scheduled(fixedDelayString = "${bookworm.orders.release-interval-ms:60000}")
    public void run() {
        release();
    }

    /** Separate from run() so tests can call it directly. Each order is released in its own transaction. */
    public int release() {
        OffsetDateTime cutoff = OffsetDateTime.now(clock).minusMinutes(props.orders().pendingExpiryMinutes());
        int released = 0;
        for (Long id : orders.findIdsByStatusAndPlacedAtBefore(OrderStatus.PENDING_PAYMENT, cutoff)) {
            try {
                if (cancellation.expireIfStillPending(id)) released++;
            } catch (RuntimeException e) {
                log.warn("Could not release pending order {}", id, e);
            }
        }
        if (released > 0) log.info("Released {} unpaid orders", released);
        return released;
    }
}
