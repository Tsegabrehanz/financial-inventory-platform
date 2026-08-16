package com.example.finventory.web.dto;

import java.math.BigDecimal;

/** Total inventory value for one currency (active items priced in that currency). */
public record InventoryValueDto(String currency, BigDecimal totalValue) {
}
