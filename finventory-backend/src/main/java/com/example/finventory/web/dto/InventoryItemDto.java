package com.example.finventory.web.dto;

import com.example.finventory.domain.InventoryItem;

import java.math.BigDecimal;

/** Read-only JSON shape for an {@link InventoryItem}. */
public record InventoryItemDto(
        Long id,
        String sku,
        String name,
        String category,
        int quantityOnHand,
        int reorderThreshold,
        BigDecimal unitPrice,
        String currency,
        boolean lowStock,
        boolean active
) {
    public static InventoryItemDto from(InventoryItem item) {
        return new InventoryItemDto(
                item.getId(),
                item.getSku(),
                item.getName(),
                item.getCategory(),
                item.getQuantityOnHand(),
                item.getReorderThreshold(),
                item.getUnitPrice(),
                item.getCurrency(),
                item.isLowStock(),
                item.isActive()
        );
    }
}
