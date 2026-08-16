package com.example.finventory.service;

import com.example.finventory.domain.InventoryItem;
import com.example.finventory.domain.TransactionType;
import com.example.finventory.domain.User;
import com.example.finventory.repository.InventoryItemRepository;
import com.example.finventory.web.dto.ImportResultDto;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * CsvImportService
 *
 * <p><b>Responsibility:</b> bulk-creates {@link InventoryItem}s or
 * financial transactions from an uploaded CSV file. Delegates the actual
 * creation of each row to {@link InventoryService}/{@link
 * TransactionService} - identical validation and side effects (audit
 * trail rows, real-time notifications) as creating one record by hand
 * through the normal API, just looped over many rows.</p>
 *
 * <p>Processes every row even if earlier rows failed - a malformed row
 * is recorded in the returned {@link ImportResultDto#errors()} rather
 * than aborting the whole import, so one typo doesn't waste an
 * otherwise-valid 500-row file.</p>
 *
 * <p><b>Expected formats</b> (header row required, exact column order):</p>
 * <pre>
 * Inventory:    sku,name,category,quantityOnHand,reorderThreshold,unitPrice
 * Transactions: type,amount,category,description,relatedItemSku
 * </pre>
 * <p>{@code relatedItemSku} may be blank. {@code type} is {@code INCOME}
 * or {@code EXPENSE}.</p>
 */
@Service
public class CsvImportService {

    private final InventoryService inventoryService;
    private final TransactionService transactionService;
    private final InventoryItemRepository inventoryItemRepository;

    public CsvImportService(InventoryService inventoryService, TransactionService transactionService, InventoryItemRepository inventoryItemRepository) {
        this.inventoryService = inventoryService;
        this.transactionService = transactionService;
        this.inventoryItemRepository = inventoryItemRepository;
    }

    public ImportResultDto importInventory(MultipartFile file) throws IOException {
        List<List<String>> rows = readDataRows(file);
        List<String> errors = new ArrayList<>();
        int successCount = 0;

        for (int i = 0; i < rows.size(); i++) {
            int rowNumber = i + 2; // +1 for 0-index, +1 for the header row
            List<String> row = rows.get(i);
            try {
                if (row.size() < 6) {
                    throw new IllegalArgumentException("expected at least 6 columns (sku,name,category,quantityOnHand,reorderThreshold,unitPrice[,currency]), got " + row.size());
                }
                String sku = row.get(0);
                String name = row.get(1);
                String category = row.get(2).isBlank() ? null : row.get(2);
                int quantityOnHand = Integer.parseInt(row.get(3));
                int reorderThreshold = Integer.parseInt(row.get(4));
                BigDecimal unitPrice = new BigDecimal(row.get(5));
                // Currency is an optional 7th column, added after this format was
                // first shipped - older 6-column files still import fine and fall
                // back to InventoryService's configured default currency.
                String currency = row.size() >= 7 ? row.get(6) : null;

                inventoryService.createItem(sku, name, category, quantityOnHand, reorderThreshold, unitPrice, currency);
                successCount++;
            } catch (Exception e) {
                errors.add("Row " + rowNumber + ": " + e.getMessage());
            }
        }

        return new ImportResultDto(rows.size(), successCount, errors);
    }

    public ImportResultDto importTransactions(MultipartFile file, User performedBy) throws IOException {
        List<List<String>> rows = readDataRows(file);
        List<String> errors = new ArrayList<>();
        int successCount = 0;

        for (int i = 0; i < rows.size(); i++) {
            int rowNumber = i + 2;
            List<String> row = rows.get(i);
            try {
                if (row.size() < 5) {
                    throw new IllegalArgumentException("expected at least 5 columns (type,amount,category,description,relatedItemSku[,currency]), got " + row.size());
                }
                TransactionType type = TransactionType.valueOf(row.get(0).toUpperCase());
                BigDecimal amount = new BigDecimal(row.get(1));
                String category = row.get(2);
                String description = row.get(3).isBlank() ? null : row.get(3);
                String relatedSku = row.get(4);
                // Currency is an optional 6th column, added after this format was
                // first shipped - older 5-column files still import fine and fall
                // back to TransactionService's configured default currency.
                String currency = row.size() >= 6 ? row.get(5) : null;

                Long relatedItemId = null;
                if (!relatedSku.isBlank()) {
                    InventoryItem item = inventoryItemRepository.findBySku(relatedSku)
                            .orElseThrow(() -> new IllegalArgumentException("no inventory item with SKU '" + relatedSku + "'"));
                    relatedItemId = item.getId();
                }

                transactionService.recordTransaction(type, amount, currency, category, description, relatedItemId, performedBy);
                successCount++;
            } catch (Exception e) {
                errors.add("Row " + rowNumber + ": " + e.getMessage());
            }
        }

        return new ImportResultDto(rows.size(), successCount, errors);
    }

    /** Reads the file, skips the header row, and returns each remaining row as parsed fields. */
    private List<List<String>> readDataRows(MultipartFile file) throws IOException {
        List<List<String>> rows = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String line = reader.readLine(); // header - discarded
            if (line == null) {
                return rows;
            }
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                rows.add(CsvUtil.parseLine(line));
            }
        }
        return rows;
    }
}
