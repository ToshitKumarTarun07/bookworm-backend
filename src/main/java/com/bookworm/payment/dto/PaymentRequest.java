package com.bookworm.payment.dto;

import com.bookworm.payment.entity.PaymentMethod;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Per-method fields are validated in PaymentValidator. The card number and CVV are used only to validate
 * and to derive a masked instrument; neither is persisted or logged (toString is overridden for that reason).
 */
public record PaymentRequest(
        @NotNull PaymentMethod method,
        @Size(max = 30) String cardNumber,
        @Size(max = 100) String nameOnCard,
        @Size(max = 7) String expiry,
        @Size(max = 4) String cvv,
        @Size(max = 100) String upiId,
        @Size(max = 20) String walletId) {

    @Override
    public String toString() {
        return "PaymentRequest[method=" + method + "]";
    }
}
