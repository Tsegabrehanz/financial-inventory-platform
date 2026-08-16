package com.example.finventory.service;

import com.example.finventory.domain.InventoryItem;
import com.example.finventory.domain.MovementType;
import com.example.finventory.domain.StockMovement;
import com.example.finventory.domain.User;
import com.example.finventory.repository.InventoryItemRepository;
import com.example.finventory.repository.StockMovementRepository;
import com.example.finventory.ws.RealtimeNotifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * InventoryService
 *
 * <p><b>Responsibility:</b> all business rules for {@link InventoryItem}
 * lifecycle and stock changes:</p>
 * <ul>
 *   <li>Creating, editing, and soft-deleting (deactivating) items.</li>
 *   <li>Recording stock movements (IN/OUT/ADJUSTMENT) - always paired
 *       with updating {@code quantityOnHand} and writing a {@link
 *       StockMovement} audit row, in the same transaction, so the two
 *       can never drift apart.</li>
 *   <li>Rejecting movements that would drive quantity negative, and
 *       rejecting any mutation of a deactivated item.</li>
 *   <li>Pushing a lightweight real-time notification after every
 *       successful write.</li>
 * </ul>
 *
 * <p>{@code @Transactional} on the mutating methods gives the same
 * atomicity guarantee this project's earlier Jakarta EE sibling relied on
 * {@code @Stateless} EJBs for - here, Spring's declarative transaction
 * management does the equivalent job.</p>
 */
@Service
public class InventoryService {

    private final InventoryItemRepository itemRepository;
    private final StockMovementRepository movementRepository;
    private final RealtimeNotifier realtimeNotifier;
    private final String defaultCurrency;

    public InventoryService(
            InventoryItemRepository itemRepository,
            StockMovementRepository movementRepository,
            RealtimeNotifier realtimeNotifier,
            @Value("${app.currency.default:EUR}") String defaultCurrency) {
        this.itemRepository = itemRepository;
        this.movementRepository = movementRepository;
        this.realtimeNotifier = realtimeNotifier;
        this.defaultCurrency = defaultCurrency;
    }

    @Transactional
    public InventoryItem createItem(String sku, String name, String category, int initialQuantity, int reorderThreshold, BigDecimal unitPrice, String currency) {
        String resolvedCurrency = (currency == null || currency.isBlank()) ? defaultCurrency : currency.toUpperCase();
        InventoryItem item = new InventoryItem(sku, name, category, initialQuantity, reorderThreshold, unitPrice, resolvedCurrency);
        InventoryItem saved = itemRepository.save(item);
        realtimeNotifier.notifyInventoryChanged(saved.getId());
        return saved;
    }

    @Transactional
    public InventoryItem updateItem(Long itemId, String name, String category, int reorderThreshold, BigDecimal unitPrice, String currency) {
        InventoryItem item = requireActiveItem(itemId);
        item.setName(name);
        item.setCategory(category);
        item.setReorderThreshold(reorderThreshold);
        item.setUnitPrice(unitPrice);
        if (currency != null && !currency.isBlank()) {
            item.setCurrency(currency.toUpperCase());
        }
        InventoryItem saved = itemRepository.save(item);
        realtimeNotifier.notifyInventoryChanged(itemId);
        return saved;
    }

    @Transactional
    public void deactivateItem(Long itemId) {
        InventoryItem item = requireActiveItem(itemId);
        item.setActive(false);
        itemRepository.save(item);
        realtimeNotifier.notifyInventoryChanged(itemId);
    }

    @Transactional
    public InventoryItem reactivateItem(Long itemId) {
        InventoryItem item = itemRepository.findById(itemId).orElseThrow(() -> new ItemNotFoundException(itemId));
        item.setActive(true);
        InventoryItem saved = itemRepository.save(item);
        realtimeNotifier.notifyInventoryChanged(itemId);
        return saved;
    }

    @Transactional
    public StockMovement recordMovement(Long itemId, MovementType type, int quantity, String note, User performedBy) {
        InventoryItem item = requireActiveItem(itemId);

        int delta = switch (type) {
            case IN -> requirePositive(quantity, "IN");
            case OUT -> -requirePositive(quantity, "OUT");
            case ADJUSTMENT -> requireNonZero(quantity); // signed: positive increases, negative decreases
        };

        int newQuantity = item.getQuantityOnHand() + delta;
        if (newQuantity < 0) {
            throw new InsufficientStockException(itemId, item.getQuantityOnHand(), Math.abs(delta));
        }

        item.setQuantityOnHand(newQuantity);

        StockMovement movement = new StockMovement(item, type, quantity, newQuantity, performedBy, Instant.now(), note);
        StockMovement saved = movementRepository.save(movement);

        realtimeNotifier.notifyInventoryChanged(itemId);
        return saved;
    }

    private InventoryItem requireActiveItem(Long itemId) {
        InventoryItem item = itemRepository.findById(itemId).orElseThrow(() -> new ItemNotFoundException(itemId));
        if (!item.isActive()) {
            throw new IllegalArgumentException("Item " + itemId + " has been deleted (deactivated) and cannot be modified - reactivate it first");
        }
        return item;
    }

    private int requirePositive(int quantity, String movementTypeName) {
        if (quantity <= 0) {
            throw new IllegalArgumentException(movementTypeName + " movements require a positive quantity");
        }
        return quantity;
    }

    private int requireNonZero(int quantity) {
        if (quantity == 0) {
            throw new IllegalArgumentException("ADJUSTMENT movements require a non-zero quantity");
        }
        return quantity;
    }

    public List<InventoryItem> findAll() {
        return itemRepository.findByActiveTrue();
    }

    public List<InventoryItem> findAllIncludingInactive() {
        return itemRepository.findAll();
    }

    public InventoryItem findById(Long id) {
        return itemRepository.findById(id).orElseThrow(() -> new ItemNotFoundException(id));
    }

    public List<InventoryItem> findLowStockItems() {
        return itemRepository.findLowStockItems();
    }

    public List<StockMovement> findRecentMovements() {
        return movementRepository.findTop20ByOrderByTimestampDesc();
    }

    public List<StockMovement> findMovementsForItem(InventoryItem item) {
        return movementRepository.findByItemOrderByTimestampDesc(item);
    }
}
