package com.example.finventory.service;

import com.example.finventory.domain.InventoryItem;
import com.example.finventory.domain.TransactionStatus;
import com.example.finventory.domain.TransactionType;
import com.example.finventory.repository.FinancialTransactionRepository;
import com.example.finventory.repository.InventoryItemRepository;
import com.example.finventory.repository.StockMovementRepository;
import com.example.finventory.web.dto.CategoryTotalDto;
import com.example.finventory.web.dto.CurrencySummaryDto;
import com.example.finventory.web.dto.DashboardSummaryDto;
import com.example.finventory.web.dto.InventoryItemDto;
import com.example.finventory.web.dto.InventoryValueDto;
import com.example.finventory.web.dto.StockMovementDto;
import com.example.finventory.web.dto.TransactionDto;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * AnalyticsService
 *
 * <p><b>Responsibility:</b> assembles the single {@link
 * DashboardSummaryDto} the frontend's dashboard renders from - inventory
 * value, low-stock alerts, a trailing-30-day income/expense summary, a
 * category breakdown, pending-approval count, and recent activity.
 * Read-only; owns no write logic of its own.</p>
 *
 * <p>Every money total is broken down <b>per currency</b>, never summed
 * across currencies - see {@code FinancialTransactionRepository}'s
 * Javadoc for why that would be a real correctness bug, not just a
 * missing feature.</p>
 */
@Service
public class AnalyticsService {

    private static final int TRAILING_WINDOW_DAYS = 30;

    private final InventoryItemRepository itemRepository;
    private final StockMovementRepository movementRepository;
    private final FinancialTransactionRepository transactionRepository;

    public AnalyticsService(InventoryItemRepository itemRepository, StockMovementRepository movementRepository, FinancialTransactionRepository transactionRepository) {
        this.itemRepository = itemRepository;
        this.movementRepository = movementRepository;
        this.transactionRepository = transactionRepository;
    }

    public DashboardSummaryDto buildDashboardSummary() {
        List<InventoryItem> allItems = itemRepository.findByActiveTrue();
        List<InventoryItem> lowStockItems = itemRepository.findLowStockItems();

        List<InventoryValueDto> inventoryValueByCurrency = allItems.stream()
                .collect(java.util.stream.Collectors.groupingBy(
                        InventoryItem::getCurrency,
                        LinkedHashMap::new,
                        java.util.stream.Collectors.mapping(
                                item -> item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantityOnHand())),
                                java.util.stream.Collectors.reducing(BigDecimal.ZERO, BigDecimal::add))))
                .entrySet().stream()
                .map(e -> new InventoryValueDto(e.getKey(), e.getValue()))
                .toList();

        Instant windowStart = Instant.now().minus(TRAILING_WINDOW_DAYS, ChronoUnit.DAYS);
        Instant now = Instant.now();

        List<CurrencySummaryDto> last30DaysByCurrency = buildCurrencySummaries(windowStart, now);

        List<CategoryTotalDto> categoryTotals = transactionRepository.sumByCategoryBetween(windowStart, now).stream()
                .map(row -> new CategoryTotalDto((String) row[0], row[1].toString(), (String) row[2], (BigDecimal) row[3]))
                .toList();

        List<TransactionDto> recentTransactions = transactionRepository.findTop20ByOrderByTimestampDesc().stream()
                .map(TransactionDto::from)
                .toList();

        List<StockMovementDto> recentMovements = movementRepository.findTop20ByOrderByTimestampDesc().stream()
                .map(StockMovementDto::from)
                .toList();

        long pendingApprovalCount = transactionRepository.countByStatus(TransactionStatus.PENDING_APPROVAL);

        return new DashboardSummaryDto(
                inventoryValueByCurrency,
                allItems.size(),
                lowStockItems.size(),
                last30DaysByCurrency,
                pendingApprovalCount,
                lowStockItems.stream().map(InventoryItemDto::from).toList(),
                categoryTotals,
                recentTransactions,
                recentMovements
        );
    }

    /** Turns the repository's flat (currency, type, sum) rows into one income/expense/net summary per currency. */
    private List<CurrencySummaryDto> buildCurrencySummaries(Instant from, Instant to) {
        Map<String, BigDecimal[]> byCurrency = new LinkedHashMap<>(); // [income, expense]

        for (Object[] row : transactionRepository.sumByCurrencyAndTypeBetween(from, to)) {
            String currency = (String) row[0];
            TransactionType type = TransactionType.valueOf(row[1].toString());
            BigDecimal amount = (BigDecimal) row[2];

            BigDecimal[] totals = byCurrency.computeIfAbsent(currency, k -> new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
            if (type == TransactionType.INCOME) {
                totals[0] = totals[0].add(amount);
            } else {
                totals[1] = totals[1].add(amount);
            }
        }

        return byCurrency.entrySet().stream()
                .map(e -> new CurrencySummaryDto(e.getKey(), e.getValue()[0], e.getValue()[1], e.getValue()[0].subtract(e.getValue()[1])))
                .toList();
    }
}
