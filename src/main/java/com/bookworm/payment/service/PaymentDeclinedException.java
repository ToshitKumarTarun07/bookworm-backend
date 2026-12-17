package com.bookworm.payment.service;

import com.bookworm.common.ApiException;
import org.springframework.http.HttpStatus;

/** Thrown after a FAILED payment row has been committed (see PaymentService noRollbackFor). */
public class PaymentDeclinedException extends ApiException {
    public PaymentDeclinedException(String reason) {
        super(HttpStatus.PAYMENT_REQUIRED, "PAYMENT_FAILED", reason);
    }
}
