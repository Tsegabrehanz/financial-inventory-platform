package com.example.finventory.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

/**
 * JSON request body for {@code PUT /api/inventory/{id}} (ADMIN/SUPER_ADMIN
 * only). Deliberately excludes {@code sku} (the item's stable business
 * key - not editable) and {@code quantityOnHand} (only ever changed via
 * a recorded {@code StockMovement}, never a direct edit, so the audit
 * trail stays complete).
 */
public record UpdateItemRequest(
        @NotBlank String name,
        String category,
        @PositiveOrZero int reorderThreshold,
        @NotNull BigDecimal unitPrice,
        String currency
) {
}
