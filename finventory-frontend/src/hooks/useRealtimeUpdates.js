// useRealtimeUpdates.js
//
// Responsibility: subscribes to the backend's /topic/updates STOMP feed
// and invokes a callback whenever a change-notification arrives. The
// message itself carries no business data (see the backend's
// WebSocketConfig Javadoc for why) - callers are expected to re-fetch
// the data they care about when notified, not read it off the message.
//
// Deliberately tolerant of connection failure: if the socket can't
// connect (e.g. during local dev before the backend is up), the app
// still works via each page's own initial REST fetch - this hook only
// adds the "update live without a manual refresh" behavior on top.

import { useEffect, useRef } from "react";
import { Client } from "@stomp/stompjs";
import { API_BASE } from "../api";

function wsUrl() {
  // The backend's SockJS endpoint is a plain HTTP(S) URL; @stomp/stompjs's
  // webSocketFactory + sockjs-client would be the "proper" SockJS path,
  // but a plain native WebSocket to the raw /ws endpoint (bypassing
  // SockJS's HTTP fallback machinery) is simpler and sufficient for a
  // modern-browser target like this project's.
  const httpBase = API_BASE.replace(/\/api\/?$/, "");
  return httpBase.replace(/^http/, "ws") + "/ws";
}

export function useRealtimeUpdates(onUpdate) {
  const clientRef = useRef(null);

  useEffect(() => {
    const client = new Client({
      brokerURL: wsUrl(),
      reconnectDelay: 5000,
      onConnect: () => {
        client.subscribe("/topic/updates", (message) => {
          try {
            onUpdate(JSON.parse(message.body));
          } catch {
            onUpdate(null);
          }
        });
      },
      onStompError: () => {
        // Silently degrade - pages still work via their own REST fetch.
      },
    });

    client.activate();
    clientRef.current = client;

    return () => {
      client.deactivate();
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);
}
