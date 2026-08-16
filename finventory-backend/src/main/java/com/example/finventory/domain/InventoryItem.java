package com.example.finventory.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;

/**
 * InventoryItem
 *
 * <p><b>Responsibility:</b> a single stocked item - its identity (SKU,
 * name), current on-hand quantity, reorder threshold, and unit price
 * (with its currency). Deliberately holds no movement logic: {@code
 * quantityOnHand} is only ever changed by {@code InventoryService},
 * always alongside a {@link StockMovement} record, so there is never a
 * quantity change with no corresponding audit trail entry.</p>
 *
 * <p><b>{@code active}</b>: items are soft-deleted, never physically
 * removed. Deleting an item outright would either orphan the {@code
 * StockMovement}/{@code FinancialTransaction} rows that reference it, or
 * require cascading deletes into financial history - neither acceptable
 * for an auditable system, the same reasoning already applied to user
 * accounts ({@code UserManagementService} has no delete either). {@code
 * DELETE /api/inventory/{id}} sets {@code active=false}; the item stops
 * appearing in the default list and can no longer be edited or receive
 * new movements, but its history remains intact and queryable.</p>
 *
 * <p>{@code @Version} enables optimistic locking - meaningful here since
 * two staff members could plausibly record stock movements on the same
 * item concurrently.</p>
 */
@Entity
@Table(name = "inventory_item")
public class InventoryItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String sku;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(length = 80)
    private String category;

    @Column(name = "quantity_on_hand", nullable = false)
    private int quantityOnHand;

    @Column(name = "reorder_threshold", nullable = false)
    private int reorderThreshold;

    @Column(name = "unit_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(nullable = false)
    private boolean active = true;

    @Version
    private Long version;

    protected InventoryItem() {
        // required by JPA
    }

    public InventoryItem(String sku, String name, String category, int quantityOnHand, int reorderThreshold, BigDecimal unitPrice, String currency) {
        this.sku = sku;
        this.name = name;
        this.category = category;
        this.quantityOnHand = quantityOnHand;
        this.reorderThreshold = reorderThreshold;
        this.unitPrice = unitPrice;
        this.currency = currency;
    }

    public Long getId() {
        return id;
    }

    public String getSku() {
        return sku;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public int getQuantityOnHand() {
        return quantityOnHand;
    }

    public void setQuantityOnHand(int quantityOnHand) {
        this.quantityOnHand = quantityOnHand;
    }

    public int getReorderThreshold() {
        return reorderThreshold;
    }

    public void setReorderThreshold(int reorderThreshold) {
        this.reorderThreshold = reorderThreshold;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public boolean isLowStock() {
        return quantityOnHand <= reorderThreshold;
    }
}
