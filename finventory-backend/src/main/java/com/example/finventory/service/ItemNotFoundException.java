package com.example.finventory.service;

/** Signals that an inventory item id passed to {@code InventoryService} does not exist. */
public class ItemNotFoundException extends RuntimeException {
    public ItemNotFoundException(Long itemId) {
        super("No inventory item found with id " + itemId);
    }
}
