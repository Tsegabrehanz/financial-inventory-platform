package com.example.finventory.web;

import com.example.finventory.service.CsvImportService;
import com.example.finventory.service.CurrentUserService;
import com.example.finventory.web.dto.ImportResultDto;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * ImportController
 *
 * <p><b>Responsibility:</b> the REST surface for bulk CSV import.
 * Restricted to ADMIN/SUPER_ADMIN - importing hundreds of inventory
 * items or financial transactions in one request is exactly the kind of
 * operation that shouldn't be available to STAFF. All parsing and
 * row-level business logic lives in {@link CsvImportService}; this
 * class only handles the HTTP multipart upload and delegates.</p>
 */
@RestController
@RequestMapping("/api/import")
@PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
public class ImportController {

    private final CsvImportService csvImportService;
    private final CurrentUserService currentUserService;

    public ImportController(CsvImportService csvImportService, CurrentUserService currentUserService) {
        this.csvImportService = csvImportService;
        this.currentUserService = currentUserService;
    }

    @PostMapping("/inventory")
    public ImportResultDto importInventory(@RequestParam("file") MultipartFile file) throws IOException {
        return csvImportService.importInventory(file);
    }

    @PostMapping("/transactions")
    public ImportResultDto importTransactions(@RequestParam("file") MultipartFile file) throws IOException {
        return csvImportService.importTransactions(file, currentUserService.getCurrentUser());
    }
}
