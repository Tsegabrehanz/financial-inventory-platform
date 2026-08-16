package com.example.finventory.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

/**
 * WebSocketConfig
 *
 * <p><b>Responsibility:</b> registers a STOMP-over-WebSocket endpoint at
 * {@code /ws} with a simple in-memory broker on {@code /topic}, used
 * exclusively to push lightweight "something changed" notifications to
 * connected dashboards (see {@code RealtimeNotifier}).</p>
 *
 * <p><b>Deliberate design choice:</b> messages sent over this socket
 * never carry business data (no amounts, no item details) - only an
 * event name and an id. The frontend reacts to a push by re-fetching the
 * relevant data through the normal authenticated REST API. This keeps
 * the WebSocket channel itself free of any authorization logic (it is
 * intentionally left open in {@code SecurityConfig}), while the actual
 * data still only ever flows through JWT-protected REST endpoints -
 * avoiding the complexity (and risk of subtle bugs) of enforcing
 * per-message authentication inside the STOMP layer for what is, in
 * this platform, a non-sensitive "please refresh" signal.</p>
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic");
        registry.setApplicationDestinationPrefixes("/app");
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // Plain native WebSocket (no SockJS fallback) - matches the
        // frontend's @stomp/stompjs client, which connects via a native
        // WebSocket URL directly rather than the SockJS HTTP-handshake
        // protocol. Mixing a SockJS-registered endpoint with a native
        // WebSocket client causes a handshake mismatch, not a working
        // fallback - keeping both sides plain avoids that entirely.
        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns("*");
    }
}
