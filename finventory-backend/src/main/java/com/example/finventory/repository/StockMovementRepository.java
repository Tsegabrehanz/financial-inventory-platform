package com.example.finventory.repository;

import com.example.finventory.domain.InventoryItem;
import com.example.finventory.domain.StockMovement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * StockMovementRepository
 *
 * <p><b>Responsibility:</b> data access for {@link StockMovement} - the
 * inventory audit trail. Read-only from the application's perspective
 * beyond insertion; movements are never updated or deleted.</p>
 */
public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {

    List<StockMovement> findByItemOrderByTimestampDesc(InventoryItem item);

    List<StockMovement> findTop20ByOrderByTimestampDesc();
}
