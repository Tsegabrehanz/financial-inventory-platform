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

import java.time.Instant;

/**
 * StockMovement
 *
 * <p><b>Responsibility:</b> one immutable audit-trail row for a change to
 * an {@link InventoryItem}'s quantity - what changed, by how much, why,
 * who performed it, and when. Written exclusively by
 * {@code InventoryService} in the same transaction as the quantity
 * update itself, so a quantity change without a matching movement record
 * is structurally impossible. Never updated or deleted after creation.</p>
 */
@Entity
@Table(name = "stock_movement")
public class StockMovement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "item_id", nullable = false)
    private InventoryItem item;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MovementType type;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "resulting_quantity", nullable = false)
    private int resultingQuantity;

    @ManyToOne
    @JoinColumn(name = "performed_by", nullable = false)
    private User performedBy;

    @Column(nullable = false)
    private Instant timestamp;

    @Column(length = 300)
    private String note;

    protected StockMovement() {
        // required by JPA
    }

    public StockMovement(InventoryItem item, MovementType type, int quantity, int resultingQuantity, User performedBy, Instant timestamp, String note) {
        this.item = item;
        this.type = type;
        this.quantity = quantity;
        this.resultingQuantity = resultingQuantity;
        this.performedBy = performedBy;
        this.timestamp = timestamp;
        this.note = note;
    }

    public Long getId() {
        return id;
    }

    public InventoryItem getItem() {
        return item;
    }

    public MovementType getType() {
        return type;
    }

    public int getQuantity() {
        return quantity;
    }

    public int getResultingQuantity() {
        return resultingQuantity;
    }

    public User getPerformedBy() {
        return performedBy;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public String getNote() {
        return note;
    }
}
