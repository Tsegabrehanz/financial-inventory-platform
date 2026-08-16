package com.example.finventory.service;

import com.example.finventory.domain.FinancialTransaction;
import com.example.finventory.domain.InventoryItem;
import com.example.finventory.repository.FinancialTransactionRepository;
import com.example.finventory.repository.InventoryItemRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * CsvExportService
 *
 * <p><b>Responsibility:</b> generates downloadable CSV reports for
 * inventory and transactions - the read-side counterpart to {@link
 * CsvImportService}. Uses the same column formats as import (so a
 * report exported from one instance can be re-imported into another),
 * plus a few extra read-only columns (e.g. transaction status) that
 * import doesn't accept.</p>
 *
 * <p>No external CSV library dependency, matching {@code CsvImportService}
 * and {@code CsvUtil} - a value containing a comma, quote, or newline is
 * wrapped in quotes with any internal quotes doubled, which is enough
 * for this project's own data (no external, untrusted CSV content is
 * ever written here).</p>
 */
@Service
public class CsvExportService {

    private final InventoryItemRepository itemRepository;
    private final FinancialTransactionRepository transactionRepository;

    public CsvExportService(InventoryItemRepository itemRepository, FinancialTransactionRepository transactionRepository) {
        this.itemRepository = itemRepository;
        this.transactionRepository = transactionRepository;
    }

    public String exportInventoryCsv() {
        List<InventoryItem> items = itemRepository.findAll();

        StringBuilder csv = new StringBuilder();
        csv.append("sku,name,category,quantityOnHand,reorderThreshold,unitPrice,currency,active\n");
        for (InventoryItem item : items) {
            csv.append(field(item.getSku())).append(',')
                    .append(field(item.getName())).append(',')
                    .append(field(item.getCategory())).append(',')
                    .append(item.getQuantityOnHand()).append(',')
                    .append(item.getReorderThreshold()).append(',')
                    .append(item.getUnitPrice()).append(',')
                    .append(field(item.getCurrency())).append(',')
                    .append(item.isActive())
                    .append('\n');
        }
        return csv.toString();
    }

    public String exportTransactionsCsv() {
        List<FinancialTransaction> transactions = transactionRepository.findAll();

        StringBuilder csv = new StringBuilder();
        csv.append("type,amount,currency,category,description,relatedItemSku,performedBy,timestamp,status,approvedBy,voidReason\n");
        for (FinancialTransaction t : transactions) {
            csv.append(field(t.getType().name())).append(',')
                    .append(t.getAmount()).append(',')
                    .append(field(t.getCurrency())).append(',')
                    .append(field(t.getCategory())).append(',')
                    .append(field(t.getDescription())).append(',')
                    .append(field(t.getRelatedItem() != null ? t.getRelatedItem().getSku() : "")).append(',')
                    .append(field(t.getPerformedBy().getUsername())).append(',')
                    .append(t.getTimestamp()).append(',')
                    .append(field(t.getStatus().name())).append(',')
                    .append(field(t.getApprovedBy() != null ? t.getApprovedBy().getUsername() : "")).append(',')
                    .append(field(t.getVoidReason()))
                    .append('\n');
        }
        return csv.toString();
    }

    /** Quotes a field if it contains a comma, quote, or newline; doubles any internal quotes. Null becomes an empty field. */
    private String field(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
