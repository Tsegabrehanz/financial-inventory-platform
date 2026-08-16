package com.example.finventory.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

/** JSON request body for {@code POST /api/transactions}. {@code currency} is optional - defaults to {@code app.currency.default} if omitted. */
public record CreateTransactionRequest(
        @NotNull String type, // "INCOME" | "EXPENSE"
        @NotNull @Positive BigDecimal amount,
        String currency,
        @NotBlank String category,
        String description,
        Long relatedItemId // optional
) {
}
