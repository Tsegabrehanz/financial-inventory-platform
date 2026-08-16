package com.example.finventory.web.dto;

import java.util.List;

/**
 * DashboardSummaryDto
 *
 * <p>Aggregate response for {@code GET /api/analytics/dashboard} -
 * everything the dashboard's top-level view needs in one call.</p>
 *
 * <p>Money totals are reported per currency ({@code inventoryValueByCurrency},
 * {@code last30DaysByCurrency}) rather than as a single flat number - see
 * {@code CurrencySummaryDto}'s Javadoc for why.</p>
 */
public record DashboardSummaryDto(
        List<InventoryValueDto> inventoryValueByCurrency,
        int totalItemCount,
        int lowStockItemCount,
        List<CurrencySummaryDto> last30DaysByCurrency,
        long pendingApprovalCount,
        List<InventoryItemDto> lowStockItems,
        List<CategoryTotalDto> categoryTotals,
        List<TransactionDto> recentTransactions,
        List<StockMovementDto> recentMovements
) {
}
