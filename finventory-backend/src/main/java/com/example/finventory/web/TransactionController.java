package com.example.finventory.web;

import com.example.finventory.domain.TransactionType;
import com.example.finventory.service.CurrentUserService;
import com.example.finventory.service.TransactionService;
import com.example.finventory.web.dto.CreateTransactionRequest;
import com.example.finventory.web.dto.TransactionDto;
import com.example.finventory.web.dto.VoidTransactionRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * TransactionController
 *
 * <p><b>Responsibility:</b> the REST surface for financial transactions,
 * including the approval and void workflows. Recording is open to STAFF
 * and above; approving, rejecting, or voiding is restricted to
 * ADMIN/SUPER_ADMIN, with segregation of duties enforced in {@code
 * TransactionService} for approval decisions specifically. There is
 * deliberately no edit or hard-delete endpoint - see {@code
 * FinancialTransaction}'s Javadoc.</p>
 */
@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

    private final TransactionService transactionService;
    private final CurrentUserService currentUserService;

    public TransactionController(TransactionService transactionService, CurrentUserService currentUserService) {
        this.transactionService = transactionService;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','STAFF','SUPER_ADMIN')")
    public List<TransactionDto> list() {
        return transactionService.findRecent().stream().map(TransactionDto::from).toList();
    }

    @GetMapping("/pending")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public List<TransactionDto> pending() {
        return transactionService.findPendingApproval().stream().map(TransactionDto::from).toList();
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','STAFF','SUPER_ADMIN')")
    public ResponseEntity<TransactionDto> create(@Valid @RequestBody CreateTransactionRequest request) {
        var transaction = transactionService.recordTransaction(
                TransactionType.valueOf(request.type()),
                request.amount(),
                request.currency(),
                request.category(),
                request.description(),
                request.relatedItemId(),
                currentUserService.getCurrentUser());
        return ResponseEntity.status(HttpStatus.CREATED).body(TransactionDto.from(transaction));
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public TransactionDto approve(@PathVariable Long id) {
        return TransactionDto.from(transactionService.decide(id, currentUserService.getCurrentUser(), true));
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public TransactionDto reject(@PathVariable Long id) {
        return TransactionDto.from(transactionService.decide(id, currentUserService.getCurrentUser(), false));
    }

    @PostMapping("/{id}/void")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public TransactionDto voidTransaction(@PathVariable Long id, @Valid @RequestBody VoidTransactionRequest request) {
        return TransactionDto.from(transactionService.voidTransaction(id, currentUserService.getCurrentUser(), request.reason()));
    }
}
