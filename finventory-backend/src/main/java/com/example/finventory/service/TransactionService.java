package com.example.finventory.service;

import com.example.finventory.domain.FinancialTransaction;
import com.example.finventory.domain.InventoryItem;
import com.example.finventory.domain.TransactionStatus;
import com.example.finventory.domain.TransactionType;
import com.example.finventory.domain.User;
import com.example.finventory.repository.FinancialTransactionRepository;
import com.example.finventory.repository.InventoryItemRepository;
import com.example.finventory.ws.RealtimeNotifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * TransactionService
 *
 * <p><b>Responsibility:</b> recording financial transactions and their
 * full lifecycle - approval and voiding. See {@link
 * FinancialTransaction}'s Javadoc for why there is no edit or hard
 * delete.</p>
 *
 * <ul>
 *   <li><b>Recording</b>: a transaction whose amount is below {@code
 *       app.approval.threshold} is auto-approved immediately; at or
 *       above the threshold, it starts as {@code PENDING_APPROVAL} and
 *       is excluded from dashboard totals until acted on.</li>
 *   <li><b>Approval</b>: enforces segregation of duties - the person who
 *       recorded a transaction can never be the one who approves or
 *       rejects it, even if they hold ADMIN/SUPER_ADMIN themselves.</li>
 *   <li><b>Voiding</b>: this project's equivalent of "delete" for a
 *       transaction - reverses an already-{@code APPROVED} transaction,
 *       requires a reason, and is excluded from dashboard totals from
 *       that point on. Only {@code APPROVED} transactions can be voided
 *       (not pending or already-decided ones); voiding is itself
 *       terminal - a voided transaction stays voided.</li>
 * </ul>
 */
@Service
public class TransactionService {

    private final FinancialTransactionRepository transactionRepository;
    private final InventoryItemRepository itemRepository;
    private final RealtimeNotifier realtimeNotifier;
    private final BigDecimal approvalThreshold;
    private final String defaultCurrency;

    public TransactionService(
            FinancialTransactionRepository transactionRepository,
            InventoryItemRepository itemRepository,
            RealtimeNotifier realtimeNotifier,
            @Value("${app.approval.threshold:1000}") BigDecimal approvalThreshold,
            @Value("${app.currency.default:EUR}") String defaultCurrency) {
        this.transactionRepository = transactionRepository;
        this.itemRepository = itemRepository;
        this.realtimeNotifier = realtimeNotifier;
        this.approvalThreshold = approvalThreshold;
        this.defaultCurrency = defaultCurrency;
    }

    @Transactional
    public FinancialTransaction recordTransaction(TransactionType type, BigDecimal amount, String currency, String category, String description, Long relatedItemId, User performedBy) {
        InventoryItem relatedItem = null;
        if (relatedItemId != null) {
            relatedItem = itemRepository.findById(relatedItemId).orElseThrow(() -> new ItemNotFoundException(relatedItemId));
        }

        String resolvedCurrency = (currency == null || currency.isBlank()) ? defaultCurrency : currency.toUpperCase();

        TransactionStatus initialStatus = amount.compareTo(approvalThreshold) >= 0
                ? TransactionStatus.PENDING_APPROVAL
                : TransactionStatus.APPROVED;

        FinancialTransaction transaction = new FinancialTransaction(
                type, amount, resolvedCurrency, category, description, relatedItem, performedBy, Instant.now(), initialStatus);
        FinancialTransaction saved = transactionRepository.save(transaction);

        realtimeNotifier.notifyTransactionRecorded(saved.getId());
        return saved;
    }

    @Transactional
    public FinancialTransaction decide(Long transactionId, User approver, boolean approve) {
        FinancialTransaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new TransactionNotFoundException(transactionId));

        if (transaction.getStatus() != TransactionStatus.PENDING_APPROVAL) {
            throw new InvalidTransactionStateException(transactionId, transaction.getStatus());
        }
        if (Objects.equals(transaction.getPerformedBy().getId(), approver.getId())) {
            throw new SelfApprovalNotAllowedException();
        }

        transaction.setStatus(approve ? TransactionStatus.APPROVED : TransactionStatus.REJECTED);
        transaction.setApprovedBy(approver);
        transaction.setApprovedAt(Instant.now());

        FinancialTransaction saved = transactionRepository.save(transaction);
        realtimeNotifier.notifyTransactionRecorded(saved.getId());
        return saved;
    }

    @Transactional
    public FinancialTransaction voidTransaction(Long transactionId, User voidedBy, String reason) {
        FinancialTransaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new TransactionNotFoundException(transactionId));

        if (transaction.getStatus() != TransactionStatus.APPROVED) {
            throw new VoidNotAllowedException(transactionId, transaction.getStatus());
        }

        transaction.setStatus(TransactionStatus.VOIDED);
        transaction.setVoidedBy(voidedBy);
        transaction.setVoidedAt(Instant.now());
        transaction.setVoidReason(reason);

        FinancialTransaction saved = transactionRepository.save(transaction);
        realtimeNotifier.notifyTransactionRecorded(saved.getId());
        return saved;
    }

    public List<FinancialTransaction> findRecent() {
        return transactionRepository.findTop20ByOrderByTimestampDesc();
    }

    public List<FinancialTransaction> findPendingApproval() {
        return transactionRepository.findByStatusOrderByTimestampAsc(TransactionStatus.PENDING_APPROVAL);
    }

    public long countPendingApproval() {
        return transactionRepository.countByStatus(TransactionStatus.PENDING_APPROVAL);
    }
}
