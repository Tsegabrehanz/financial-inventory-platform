package com.example.finventory.web.dto;

import jakarta.validation.constraints.NotNull;

/**
 * JSON request body for {@code POST /api/inventory/{itemId}/movements}.
 *
 * <p>{@code quantity} is always positive for {@code IN}/{@code OUT} (the
 * type itself carries the direction). For {@code ADJUSTMENT} it is a
 * signed delta - positive to increase on-hand quantity, negative to
 * decrease it (e.g. a stocktake correction or damaged-goods write-off).
 * Zero is rejected by {@code InventoryService}.</p>
 */
public record StockMovementRequest(
        @NotNull String type, // "IN" | "OUT" | "ADJUSTMENT"
        int quantity,
        String note
) {
}
