package com.example.finventory.domain;

/**
 * MovementType
 *
 * <p><b>Responsibility:</b> the three ways an inventory item's quantity
 * can change. {@code IN} and {@code OUT} are ordinary stock
 * receipt/dispatch; {@code ADJUSTMENT} covers corrections (e.g. stocktake
 * discrepancies, damaged goods write-off) and can be positive or
 * negative.</p>
 */
public enum MovementType {
    IN,
    OUT,
    ADJUSTMENT
}
