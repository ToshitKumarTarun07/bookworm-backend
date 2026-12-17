package com.bookworm.payment.gateway;

import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Component;

/**
 * Deterministic fake: approves everything except instruments ending in "0002" (cards) or UPI ids that
 * start with "fail", which lets tests and demos exercise the failure path.
 */
@Component
@ConditionalOnMissingBean(value = PaymentGateway.class, ignored = MockPaymentGateway.class)
public class MockPaymentGateway implements PaymentGateway {

    @Override
    public ChargeResult charge(ChargeRequest request) {
        String m = request.maskedInstrument() == null ? "" : request.maskedInstrument();
        if (m.endsWith("0002") || m.toLowerCase().startsWith("fail")) {
            return new ChargeResult(false, null, "Payment declined by the issuer");
        }
        return new ChargeResult(true, "MOCK-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase(), null);
    }

    @Override
    public ChargeResult refund(String gatewayReference, BigDecimal amount) {
        return new ChargeResult(true, "MOCK-RF-" + UUID.randomUUID().toString().substring(0, 10).toUpperCase(), null);
    }
}
