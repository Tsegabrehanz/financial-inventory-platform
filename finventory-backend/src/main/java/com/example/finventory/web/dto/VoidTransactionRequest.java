package com.example.finventory.web.dto;

import jakarta.validation.constraints.NotBlank;

/** JSON request body for {@code POST /api/transactions/{id}/void}. A reason is mandatory - this is a financial reversal, not a casual action. */
public record VoidTransactionRequest(@NotBlank String reason) {
}
