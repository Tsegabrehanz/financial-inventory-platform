package com.example.finventory.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

/** JSON request body for {@code POST /api/inventory} (ADMIN/SUPER_ADMIN only). {@code currency} is optional - defaults to {@code app.currency.default} if omitted. */
public record CreateItemRequest(
        @NotBlank String sku,
        @NotBlank String name,
        String category,
        @PositiveOrZero int quantityOnHand,
        @PositiveOrZero int reorderThreshold,
        @NotNull BigDecimal unitPrice,
        String currency
) {
}
