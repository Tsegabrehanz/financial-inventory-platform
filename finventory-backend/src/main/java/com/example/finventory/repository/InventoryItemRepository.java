package com.example.finventory.repository;

import com.example.finventory.domain.InventoryItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

/**
 * InventoryItemRepository
 *
 * <p><b>Responsibility:</b> data access for {@link InventoryItem},
 * including the low-stock query the analytics dashboard and alerts rely
 * on. Most queries are scoped to {@code active=true} items only - see
 * {@link InventoryItem}'s Javadoc for why deletion is a soft flag, not a
 * physical row removal.</p>
 */
public interface InventoryItemRepository extends JpaRepository<InventoryItem, Long> {

    Optional<InventoryItem> findBySku(String sku);

    List<InventoryItem> findByActiveTrue();

    @Query("SELECT i FROM InventoryItem i WHERE i.active = true AND i.quantityOnHand <= i.reorderThreshold ORDER BY i.quantityOnHand ASC")
    List<InventoryItem> findLowStockItems();
}
