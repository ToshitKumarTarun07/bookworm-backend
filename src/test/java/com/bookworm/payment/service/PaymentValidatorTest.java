package com.bookworm.payment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.bookworm.common.ApiException;
import com.bookworm.payment.dto.PaymentRequest;
import com.bookworm.payment.entity.PaymentMethod;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class PaymentValidatorTest {

    private final PaymentValidator validator =
            new PaymentValidator(Clock.fixed(Instant.parse("2025-07-01T00:00:00Z"), ZoneOffset.UTC));

    private PaymentRequest card(String number, String expiry, String cvv) {
        return new PaymentRequest(PaymentMethod.CREDIT_CARD, number, "A Name", expiry, cvv, null, null);
    }

    @Test
    void validCardIsMaskedToLastFourOnly() {
        String masked = validator.validateAndMask(card("4242 4242 4242 4242", "12/30", "123"));
        assertThat(masked).isEqualTo("**** 4242").doesNotContain("4242 4242");
    }

    @Test
    void luhnFailureIsRejected() {
        assertThatThrownBy(() -> validator.validateAndMask(card("4242424242424241", "12/30", "123")))
                .isInstanceOf(ApiException.class).extracting("code").isEqualTo("INVALID_PAYMENT_DETAILS");
    }

    @Test
    void expiredCardIsRejected() {
        assertThatThrownBy(() -> validator.validateAndMask(card("4242424242424242", "06/25", "123")))
                .isInstanceOf(ApiException.class);
    }

    @Test
    void currentMonthIsStillValid() {
        assertThat(validator.validateAndMask(card("4242424242424242", "07/25", "123"))).isEqualTo("**** 4242");
    }

    @Test
    void badCvvAndExpiryFormatAreRejected() {
        assertThatThrownBy(() -> validator.validateAndMask(card("4242424242424242", "12/30", "12")))
                .isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> validator.validateAndMask(card("4242424242424242", "13/30", "123")))
                .isInstanceOf(ApiException.class);
    }

    @Test
    void upiIdFormatIsChecked() {
        var ok = new PaymentRequest(PaymentMethod.UPI, null, null, null, null, "reader@okbank", null);
        assertThat(validator.validateAndMask(ok)).isEqualTo("reader@okbank");
        var bad = new PaymentRequest(PaymentMethod.UPI, null, null, null, null, "not-a-upi", null);
        assertThatThrownBy(() -> validator.validateAndMask(bad)).isInstanceOf(ApiException.class);
    }

    @Test
    void walletNeedsTenDigitNumberAndIsMasked() {
        var ok = new PaymentRequest(PaymentMethod.WALLET, null, null, null, null, null, "9876543210");
        assertThat(validator.validateAndMask(ok)).isEqualTo("Wallet **** 3210");
        var bad = new PaymentRequest(PaymentMethod.WALLET, null, null, null, null, null, "123");
        assertThatThrownBy(() -> validator.validateAndMask(bad)).isInstanceOf(ApiException.class);
    }

    @Test
    void requestToStringNeverLeaksCardData() {
        assertThat(card("4242424242424242", "12/30", "123").toString())
                .doesNotContain("4242").doesNotContain("123");
    }
}
