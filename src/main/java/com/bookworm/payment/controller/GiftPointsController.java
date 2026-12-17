package com.bookworm.payment.controller;

import com.bookworm.payment.dto.GiftPointsDto;
import com.bookworm.payment.service.GiftPointsService;
import com.bookworm.security.AuthUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class GiftPointsController {

    private final GiftPointsService points;

    @GetMapping("/users/me/gift-points")
    public GiftPointsDto get(@AuthenticationPrincipal AuthUser auth) {
        return points.summary(auth.getId());
    }
}
