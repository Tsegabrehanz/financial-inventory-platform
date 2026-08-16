package com.example.finventory.web;

import com.example.finventory.domain.InventoryItem;
import com.example.finventory.domain.MovementType;
import com.example.finventory.service.CurrentUserService;
import com.example.finventory.service.InventoryService;
import com.example.finventory.web.dto.CreateItemRequest;
import com.example.finventory.web.dto.InventoryItemDto;
import com.example.finventory.web.dto.StockMovementDto;
import com.example.finventory.web.dto.StockMovementRequest;
import com.example.finventory.web.dto.UpdateItemRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * InventoryController
 *
 * <p><b>Responsibility:</b> the REST surface for inventory items and
 * stock movements. Reaching any method here already implies a valid JWT
 * (enforced by {@code SecurityConfig} + {@code JwtAuthFilter}).
 * {@code @PreAuthorize} expresses the ADMIN-vs-STAFF split per endpoint:
 * both roles can view items and record movements; only ADMIN/SUPER_ADMIN
 * can create, edit, delete (deactivate), or reactivate items. All
 * business logic lives in {@code InventoryService} - this class only
 * translates HTTP &lt;-&gt; domain calls.</p>
 *
 * <p>"Delete" ({@code DELETE /api/inventory/{id}}) is a soft delete - see
 * {@code InventoryItem}'s Javadoc for why a hard delete isn't offered.</p>
 */
@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private final InventoryService inventoryService;
    private final CurrentUserService currentUserService;

    public InventoryController(InventoryService inventoryService, CurrentUserService currentUserService) {
        this.inventoryService = inventoryService;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','STAFF','SUPER_ADMIN')")
    public List<InventoryItemDto> list(@RequestParam(defaultValue = "false") boolean includeInactive) {
        var items = includeInactive ? inventoryService.findAllIncludingInactive() : inventoryService.findAll();
        return items.stream().map(InventoryItemDto::from).toList();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','STAFF','SUPER_ADMIN')")
    public InventoryItemDto get(@PathVariable Long id) {
        return InventoryItemDto.from(inventoryService.findById(id));
    }

    @GetMapping("/{id}/movements")
    @PreAuthorize("hasAnyRole('ADMIN','STAFF','SUPER_ADMIN')")
    public List<StockMovementDto> movementsForItem(@PathVariable Long id) {
        InventoryItem item = inventoryService.findById(id);
        return inventoryService.findMovementsForItem(item).stream().map(StockMovementDto::from).toList();
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ResponseEntity<InventoryItemDto> create(@Valid @RequestBody CreateItemRequest request) {
        InventoryItem item = inventoryService.createItem(
                request.sku(), request.name(), request.category(),
                request.quantityOnHand(), request.reorderThreshold(), request.unitPrice(), request.currency());
        return ResponseEntity.status(HttpStatus.CREATED).body(InventoryItemDto.from(item));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public InventoryItemDto update(@PathVariable Long id, @Valid @RequestBody UpdateItemRequest request) {
        InventoryItem item = inventoryService.updateItem(
                id, request.name(), request.category(), request.reorderThreshold(), request.unitPrice(), request.currency());
        return InventoryItemDto.from(item);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        inventoryService.deactivateItem(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/reactivate")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public InventoryItemDto reactivate(@PathVariable Long id) {
        return InventoryItemDto.from(inventoryService.reactivateItem(id));
    }

    @PostMapping("/{id}/movements")
    @PreAuthorize("hasAnyRole('ADMIN','STAFF','SUPER_ADMIN')")
    public StockMovementDto recordMovement(@PathVariable Long id, @Valid @RequestBody StockMovementRequest request) {
        MovementType type = MovementType.valueOf(request.type());
        var movement = inventoryService.recordMovement(
                id, type, request.quantity(), request.note(), currentUserService.getCurrentUser());
        return StockMovementDto.from(movement);
    }
}
