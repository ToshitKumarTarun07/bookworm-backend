package com.bookworm.payment.controller;

import com.bookworm.payment.dto.PaymentConfirmationDto;
import com.bookworm.payment.dto.PaymentDto;
import com.bookworm.payment.dto.PaymentRequest;
import com.bookworm.payment.service.PaymentService;
import com.bookworm.security.AuthUser;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/orders/{orderId}/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService payments;

    @PostMapping
    public PaymentConfirmationDto pay(@AuthenticationPrincipal AuthUser auth, @PathVariable Long orderId,
                                      @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
                                      @Valid @RequestBody PaymentRequest req) {
        return payments.pay(auth.getId(), orderId, req, idempotencyKey);
    }

    @GetMapping
    public List<PaymentDto> list(@AuthenticationPrincipal AuthUser auth, @PathVariable Long orderId) {
        return payments.list(auth.getId(), orderId);
    }
}
