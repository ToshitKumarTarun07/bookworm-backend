package com.bookworm.payment.gateway;

import com.bookworm.payment.entity.PaymentMethod;
import java.math.BigDecimal;

/** Port for the payment provider. Swap MockPaymentGateway for a real implementation by providing another bean. */
public interface PaymentGateway {

    /** Only the masked instrument ever reaches the gateway port; raw card data stays in the validator. */
    record ChargeRequest(Long orderId, PaymentMethod method, BigDecimal amount, String maskedInstrument) {}

    record ChargeResult(boolean success, String reference, String failureReason) {}

    ChargeResult charge(ChargeRequest request);

    ChargeResult refund(String gatewayReference, BigDecimal amount);
}
