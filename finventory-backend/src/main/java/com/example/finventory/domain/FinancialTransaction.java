package com.example.finventory.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * FinancialTransaction
 *
 * <p><b>Responsibility:</b> one recorded financial event - income or
 * expense, an amount in a given currency, a category (for analytics
 * grouping), an optional link back to the {@link InventoryItem} it
 * relates to (e.g. a sale or a restock purchase), and who recorded it.</p>
 *
 * <p><b>What's immutable vs. not, and why there is no edit/delete:</b>
 * {@code type}, {@code amount}, {@code currency}, {@code category},
 * {@code description}, {@code relatedItem}, {@code performedBy}, and
 * {@code timestamp} never change once created - this is a deliberate
 * design decision carried through this entire project (see every
 * service/README in this codebase) and matches BR-002 in this project's
 * own SRS: <i>"Posted financial transactions shall not be directly
 * deleted... Instead: Posted -&gt; Reversed."</i> Allowing a literal edit
 * of a posted amount would make the audit trail worthless - anyone could
 * quietly rewrite financial history. Corrections are made by recording a
 * new, offsetting transaction, or by voiding this one (see below) -
 * never by editing these fields.</p>
 *
 * <p>{@code status}, {@code approvedBy}, {@code approvedAt}, and (once
 * voided) {@code voidedBy}/{@code voidedAt}/{@code voidReason} are the
 * deliberate exception: a transaction transitions through a small,
 * well-defined state machine (see {@link TransactionStatus}), and every
 * transition is itself an audited action performed by {@code
 * TransactionService} - never a silent field edit.</p>
 */
@Entity
@Table(name = "financial_transaction")
public class FinancialTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TransactionType type;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(nullable = false, length = 80)
    private String category;

    @Column(length = 300)
    private String description;

    @ManyToOne
    @JoinColumn(name = "related_item_id")
    private InventoryItem relatedItem;

    @ManyToOne
    @JoinColumn(name = "performed_by", nullable = false)
    private User performedBy;

    @Column(nullable = false)
    private Instant timestamp;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TransactionStatus status;

    @ManyToOne
    @JoinColumn(name = "approved_by")
    private User approvedBy;

    @Column(name = "approved_at")
    private Instant approvedAt;

    @ManyToOne
    @JoinColumn(name = "voided_by")
    private User voidedBy;

    @Column(name = "voided_at")
    private Instant voidedAt;

    @Column(name = "void_reason", length = 300)
    private String voidReason;

    protected FinancialTransaction() {
        // required by JPA
    }

    public FinancialTransaction(TransactionType type, BigDecimal amount, String currency, String category, String description, InventoryItem relatedItem, User performedBy, Instant timestamp, TransactionStatus initialStatus) {
        this.type = type;
        this.amount = amount;
        this.currency = currency;
        this.category = category;
        this.description = description;
        this.relatedItem = relatedItem;
        this.performedBy = performedBy;
        this.timestamp = timestamp;
        this.status = initialStatus;
    }

    public Long getId() {
        return id;
    }

    public TransactionType getType() {
        return type;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public String getCategory() {
        return category;
    }

    public String getDescription() {
        return description;
    }

    public InventoryItem getRelatedItem() {
        return relatedItem;
    }

    public User getPerformedBy() {
        return performedBy;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public TransactionStatus getStatus() {
        return status;
    }

    public void setStatus(TransactionStatus status) {
        this.status = status;
    }

    public User getApprovedBy() {
        return approvedBy;
    }

    public void setApprovedBy(User approvedBy) {
        this.approvedBy = approvedBy;
    }

    public Instant getApprovedAt() {
        return approvedAt;
    }

    public void setApprovedAt(Instant approvedAt) {
        this.approvedAt = approvedAt;
    }

    public User getVoidedBy() {
        return voidedBy;
    }

    public void setVoidedBy(User voidedBy) {
        this.voidedBy = voidedBy;
    }

    public Instant getVoidedAt() {
        return voidedAt;
    }

    public void setVoidedAt(Instant voidedAt) {
        this.voidedAt = voidedAt;
    }

    public String getVoidReason() {
        return voidReason;
    }

    public void setVoidReason(String voidReason) {
        this.voidReason = voidReason;
    }
}
