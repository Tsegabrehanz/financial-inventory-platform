package com.example.finventory.web.dto;

import com.example.finventory.domain.FinancialTransaction;

import java.math.BigDecimal;
import java.time.Instant;

/** Read-only JSON shape for a {@link FinancialTransaction}, including its approval/void state. */
public record TransactionDto(
        Long id,
        String type,
        BigDecimal amount,
        String currency,
        String category,
        String description,
        Long relatedItemId,
        String relatedItemName,
        String performedByUsername,
        Long performedByUserId,
        Instant timestamp,
        String status,
        String approvedByUsername,
        Instant approvedAt,
        String voidedByUsername,
        Instant voidedAt,
        String voidReason
) {
    public static TransactionDto from(FinancialTransaction transaction) {
        return new TransactionDto(
                transaction.getId(),
                transaction.getType().name(),
                transaction.getAmount(),
                transaction.getCurrency(),
                transaction.getCategory(),
                transaction.getDescription(),
                transaction.getRelatedItem() != null ? transaction.getRelatedItem().getId() : null,
                transaction.getRelatedItem() != null ? transaction.getRelatedItem().getName() : null,
                transaction.getPerformedBy().getUsername(),
                transaction.getPerformedBy().getId(),
                transaction.getTimestamp(),
                transaction.getStatus().name(),
                transaction.getApprovedBy() != null ? transaction.getApprovedBy().getUsername() : null,
                transaction.getApprovedAt(),
                transaction.getVoidedBy() != null ? transaction.getVoidedBy().getUsername() : null,
                transaction.getVoidedAt(),
                transaction.getVoidReason()
        );
    }
}
