package com.bookworm.payment.service;

import com.bookworm.common.ApiException;
import com.bookworm.payment.dto.PaymentRequest;
import java.time.Clock;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Validates method-specific inputs and returns the masked instrument that is safe to store. */
@Component
@RequiredArgsConstructor
public class PaymentValidator {

    private static final Pattern UPI = Pattern.compile("^[a-zA-Z0-9._-]{2,256}@[a-zA-Z]{2,64}$");
    private static final Pattern CVV = Pattern.compile("^\\d{3,4}$");
    private static final Pattern EXPIRY = Pattern.compile("^(0[1-9]|1[0-2])/(\\d{2}|\\d{4})$");
    private static final Pattern WALLET = Pattern.compile("^\\d{10}$");

    private final Clock clock;

    public String validateAndMask(PaymentRequest r) {
        List<String> errors = new ArrayList<>();
        String masked = null;
        switch (r.method()) {
            case CREDIT_CARD, DEBIT_CARD -> masked = card(r, errors);
            case UPI -> {
                if (r.upiId() == null || !UPI.matcher(r.upiId().trim()).matches()) {
                    errors.add("upiId: must look like name@bank");
                } else {
                    masked = r.upiId().trim();
                }
            }
            case WALLET -> {
                if (r.walletId() == null || !WALLET.matcher(r.walletId().trim()).matches()) {
                    errors.add("walletId: must be the 10-digit wallet mobile number");
                } else {
                    masked = "Wallet **** " + r.walletId().trim().substring(6);
                }
            }
        }
        if (!errors.isEmpty()) {
            throw new ApiException(org.springframework.http.HttpStatus.UNPROCESSABLE_ENTITY,
                    "INVALID_PAYMENT_DETAILS", "Payment details are invalid", errors);
        }
        return masked;
    }

    private String card(PaymentRequest r, List<String> errors) {
        String number = r.cardNumber() == null ? "" : r.cardNumber().replaceAll("[ -]", "");
        String masked = null;
        if (!number.matches("^\\d{13,19}$") || !luhn(number)) {
            errors.add("cardNumber: invalid card number");
        } else {
            masked = "**** " + number.substring(number.length() - 4);
        }
        if (r.nameOnCard() == null || r.nameOnCard().isBlank()) {
            errors.add("nameOnCard: required");
        }
        if (r.cvv() == null || !CVV.matcher(r.cvv()).matches()) {
            errors.add("cvv: must be 3 or 4 digits");
        }
        if (r.expiry() == null || !EXPIRY.matcher(r.expiry()).matches()) {
            errors.add("expiry: must be MM/YY or MM/YYYY");
        } else {
            String[] parts = r.expiry().split("/");
            int year = Integer.parseInt(parts[1]);
            if (year < 100) year += 2000;
            if (YearMonth.of(year, Integer.parseInt(parts[0])).isBefore(YearMonth.now(clock))) {
                errors.add("expiry: card has expired");
            }
        }
        return masked;
    }

    static boolean luhn(String digits) {
        int sum = 0;
        boolean dbl = false;
        for (int i = digits.length() - 1; i >= 0; i--) {
            int d = digits.charAt(i) - '0';
            if (dbl) {
                d *= 2;
                if (d > 9) d -= 9;
            }
            sum += d;
            dbl = !dbl;
        }
        return sum % 10 == 0;
    }
}
