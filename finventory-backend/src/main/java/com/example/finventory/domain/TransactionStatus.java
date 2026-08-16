package com.example.finventory.domain;

/**
 * TransactionStatus
 *
 * <p><b>Responsibility:</b> the lifecycle of a {@link
 * FinancialTransaction}.</p>
 * <ul>
 *   <li>{@code APPROVED} - either auto-approved (amount below the
 *       configured threshold - see {@code app.approval.threshold}) or
 *       explicitly approved by an ADMIN/SUPER_ADMIN who did not create
 *       it.</li>
 *   <li>{@code PENDING_APPROVAL} - amount at or above the threshold;
 *       recorded but not yet counted as final until an approver acts on
 *       it.</li>
 *   <li>{@code REJECTED} - an approver declined it while still pending.
 *       Terminal - a rejected transaction is never later approved; a
 *       corrected version is recorded as a brand-new transaction
 *       instead.</li>
 *   <li>{@code VOIDED} - an already-{@code APPROVED} transaction was
 *       reversed by an ADMIN/SUPER_ADMIN with a required reason. This is
 *       this project's "delete" for transactions - see {@code
 *       FinancialTransaction}'s Javadoc for why literal editing/deletion
 *       isn't offered. Terminal, and excluded from dashboard totals the
 *       same way {@code PENDING_APPROVAL} and {@code REJECTED} are.</li>
 * </ul>
 */
public enum TransactionStatus {
    PENDING_APPROVAL,
    APPROVED,
    REJECTED,
    VOIDED
}
