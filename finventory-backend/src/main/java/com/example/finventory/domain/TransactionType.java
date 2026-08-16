package com.example.finventory.domain;

/**
 * TransactionType
 *
 * <p><b>Responsibility:</b> the two sides of a financial transaction -
 * {@code INCOME} (money in, e.g. a sale) and {@code EXPENSE} (money out,
 * e.g. a purchase or an operating cost). Deliberately simple (not
 * double-entry bookkeeping) - appropriate for the scope of this
 * platform's transaction tracking and analytics.</p>
 */
public enum TransactionType {
    INCOME,
    EXPENSE
}
