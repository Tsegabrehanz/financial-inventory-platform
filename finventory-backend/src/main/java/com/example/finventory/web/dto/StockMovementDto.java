package com.example.finventory.web.dto;

import com.example.finventory.domain.StockMovement;

import java.time.Instant;

/** Read-only JSON shape for a {@link StockMovement}. */
public record StockMovementDto(
        Long id,
        Long itemId,
        String itemName,
        String type,
        int quantity,
        int resultingQuantity,
        String performedByUsername,
        Instant timestamp,
        String note
) {
    public static StockMovementDto from(StockMovement movement) {
        return new StockMovementDto(
                movement.getId(),
                movement.getItem().getId(),
                movement.getItem().getName(),
                movement.getType().name(),
                movement.getQuantity(),
                movement.getResultingQuantity(),
                movement.getPerformedBy().getUsername(),
                movement.getTimestamp(),
                movement.getNote()
        );
    }
}
