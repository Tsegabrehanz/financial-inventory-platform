package com.example.finventory.web;

import com.example.finventory.service.CsvExportService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;

/**
 * ReportController
 *
 * <p><b>Responsibility:</b> downloadable CSV reports for inventory and
 * transactions. Open to every authenticated role - exporting data a user
 * can already see through the normal list endpoints isn't a new
 * privilege, just a different format of the same information.</p>
 *
 * <p>PDF/Excel export was considered but not added: this project avoids
 * introducing Maven dependencies (e.g. Apache POI, iText) that can't be
 * verified against Maven Central in the environment this was built in -
 * see the backend README. CSV covers the "get my data out in a portable,
 * re-importable format" need without that risk.</p>
 */
@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final CsvExportService csvExportService;

    public ReportController(CsvExportService csvExportService) {
        this.csvExportService = csvExportService;
    }

    @GetMapping("/inventory.csv")
    @PreAuthorize("hasAnyRole('ADMIN','STAFF','SUPER_ADMIN')")
    public ResponseEntity<byte[]> inventoryCsv() {
        return csvResponse(csvExportService.exportInventoryCsv(), "inventory-report.csv");
    }

    @GetMapping("/transactions.csv")
    @PreAuthorize("hasAnyRole('ADMIN','STAFF','SUPER_ADMIN')")
    public ResponseEntity<byte[]> transactionsCsv() {
        return csvResponse(csvExportService.exportTransactionsCsv(), "transactions-report.csv");
    }

    private ResponseEntity<byte[]> csvResponse(String csv, String filename) {
        byte[] body = csv.getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(filename).build().toString())
                .body(body);
    }
}
