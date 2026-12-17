package com.bookworm.shipment.controller;

import com.bookworm.security.AuthUser;
import com.bookworm.shipment.dto.ShipmentDto;
import com.bookworm.shipment.service.ShipmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class ShipmentController {

    private final ShipmentService shipments;

    @GetMapping("/orders/{id}/shipment")
    public ShipmentDto get(@AuthenticationPrincipal AuthUser auth, @PathVariable Long id) {
        return shipments.forOrder(auth.getId(), id);
    }
}
