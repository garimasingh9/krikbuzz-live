package com.krikbuzz.live.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.live.service.MatchService;
import com.krikbuzz.live.service.BallEventHistory;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.*;
import org.springframework.scheduling.annotation.Scheduled;
import jakarta.annotation.PreDestroy;

@Component
public class MatchSocketHandler extends TextWebSocketHandler {
    private final ObjectMapper json;
    private final MatchService matches;
    private final BallEventHistory history;
    private final Map<String, Map<String, OrderedBallSession>> sessions = new ConcurrentHashMap<>();
    private final Map<String, Long> reconciled = new ConcurrentHashMap<>();
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(MatchSocketHandler.class);
    private final ExecutorService workers = new ThreadPoolExecutor(4, 16, 60, TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(512), new ThreadPoolExecutor.AbortPolicy());
    public MatchSocketHandler(ObjectMapper json, @Lazy MatchService matches, BallEventHistory history) { this.json=json; this.matches=matches; this.history=history; }
    @Override public void afterConnectionEstablished(WebSocketSession raw) throws Exception {
        var params = parse(raw.getUri().getQuery());
        String id = params.getOrDefault("matchId", "demo");
        long since;
        try { since = Long.parseLong(params.getOrDefault("since", "0")); }
        catch (NumberFormatException e) { raw.close(CloseStatus.BAD_DATA); return; }
        if (since < 0) { raw.close(CloseStatus.BAD_DATA); return; }
        long committed = matches.get(id).currentSequence;
        WebSocketSession session = new ConcurrentWebSocketSessionDecorator(raw, 5000, 256 * 1024);
        OrderedBallSession ordered = new OrderedBallSession(since, workers, () -> matches.get(id).currentSequence,
                (cursor, boundary) -> history.page(id, cursor, boundary), event -> {
            try { send(session, event); } catch (Exception e) { throw new IllegalStateException("WebSocket send failed", e); }
        }, () -> { try { session.close(CloseStatus.SESSION_NOT_RELIABLE); } catch (Exception ignored) {} });
        reconciled.putIfAbsent(id, committed);
        sessions.computeIfAbsent(id, k -> new ConcurrentHashMap<>()).put(raw.getId(), ordered);
        ordered.start();
    }
    @Override public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        sessions.values().forEach(group -> { var ordered=group.remove(session.getId()); if(ordered!=null) ordered.close(); });
    }
    public void broadcastRedis(Map<String,Object> event) {
        Object id = event.get("matchId");
        if (!(id instanceof String matchId)) return;
        for (var session : sessions.getOrDefault(matchId, Map.of()).values()) session.offer(event);
    }
    @Scheduled(fixedDelayString="${krikbuzz.reconcile-interval-ms:2000}")
    public void reconcile() {
        for (var group : sessions.entrySet()) {
            if (group.getValue().isEmpty()) continue;
            String id=group.getKey();
            try {
                long cursor=reconciled.getOrDefault(id,0L), boundary=matches.get(id).currentSequence;
                for(int batch=0; batch<4 && cursor<boundary; batch++) {
                    var page=history.page(id,cursor,boundary);
                    if(page.isEmpty()) break;
                    for(var event:page) {
                        long seq=((Number)event.get("seq")).longValue();
                        if(seq!=cursor+1) throw new IllegalStateException("Committed sequence gap");
                        broadcastRedis(event); cursor=seq;
                    }
                    reconciled.put(id,cursor);
                }
            } catch (RuntimeException ex) { log.warn("Reconciliation failed for match {}", id, ex); }
        }
    }
    @PreDestroy public void shutdown() { sessions.values().forEach(group -> group.values().forEach(OrderedBallSession::close)); workers.shutdownNow(); }
    private void send(WebSocketSession session, Object event) throws Exception { if (!session.isOpen()) throw new IllegalStateException("Socket is closed"); session.sendMessage(new TextMessage(json.writeValueAsString(event))); }
    private Map<String,String> parse(String query) { var values=new HashMap<String,String>(); if(query!=null) for(String part:query.split("&")){var pair=part.split("=",2);if(pair.length==2) values.put(pair[0],pair[1]);} return values; }
}
