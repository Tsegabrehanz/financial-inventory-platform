package com.example.finventory.service;

/** Signals an OUT/ADJUSTMENT movement that would drive an item's quantity below zero. */
public class InsufficientStockException extends RuntimeException {
    public InsufficientStockException(Long itemId, int available, int requested) {
        super("Item " + itemId + " has only " + available + " on hand, cannot remove " + requested);
    }
}
