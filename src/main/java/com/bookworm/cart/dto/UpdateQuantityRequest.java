package com.bookworm.cart.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/** 0 removes the item; 1..10 sets the quantity. */
public record UpdateQuantityRequest(@Min(0) @Max(10) int quantity) {}
