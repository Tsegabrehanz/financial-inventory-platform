package com.example.finventory.ws;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * RealtimeNotifier
 *
 * <p><b>Responsibility:</b> the single place that pushes a "something
 * changed" event to {@code /topic/updates}. Called by {@code
 * InventoryService} and {@code TransactionService} right after a
 * successful write, so connected dashboards can react immediately rather
 * than waiting on their next polling interval. Carries no business data -
 * see {@code WebSocketConfig}'s Javadoc for why.</p>
 */
@Component
public class RealtimeNotifier {

    private final SimpMessagingTemplate messagingTemplate;

    public RealtimeNotifier(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    public void notifyInventoryChanged(Long itemId) {
        messagingTemplate.convertAndSend("/topic/updates", Map.of("type", "INVENTORY_CHANGED", "itemId", itemId));
    }

    public void notifyTransactionRecorded(Long transactionId) {
        messagingTemplate.convertAndSend("/topic/updates", Map.of("type", "TRANSACTION_RECORDED", "transactionId", transactionId));
    }
}
