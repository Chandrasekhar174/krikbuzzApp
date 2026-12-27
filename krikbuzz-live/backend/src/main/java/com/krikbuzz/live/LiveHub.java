package com.krikbuzz.live;

import com.krikbuzz.match.*;
import java.util.*;
import java.util.concurrent.*;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.ObjectMapper;

@Component
public class LiveHub extends TextWebSocketHandler {
    public record Envelope(String matchId, long seq, String json) {} // seq 0 = not a ball

    private static class Client {
        WebSocketSession session; String matchId; long last;
        final ExecutorService out = Executors.newSingleThreadExecutor(Thread.ofVirtual().factory());
    }

    private final Map<String, Client> clients = new HashMap<>();
    private final BallRepository balls;
    private final ObjectMapper json;
    private final StringRedisTemplate redis;

    public LiveHub(BallRepository balls, ObjectMapper json, StringRedisTemplate redis) {
        this.balls = balls; this.json = json; this.redis = redis;
    }

    @Override
    public synchronized void afterConnectionEstablished(WebSocketSession s) {
        var q = UriComponentsBuilder.fromUri(s.getUri()).build().getQueryParams();
        Client c = new Client();
        c.session = s;
        c.matchId = Objects.requireNonNullElse(q.getFirst("matchId"), "demo");
        c.last = Long.parseLong(Objects.requireNonNullElse(q.getFirst("since"), "0"));
        replay(c);
        clients.put(s.getId(), c);
    }

    public synchronized void publish(Ball ball) {
        balls.save(ball);
        redisSend(ball.matchId, ball.seq, ball);
    }

    public void broadcast(String matchId, Object message) { redisSend(matchId, 0, message); }

    private void redisSend(String matchId, long seq, Object message) {
        var envelope = new Envelope(matchId, seq, json.writeValueAsString(message));
        redis.convertAndSend("live", json.writeValueAsString(envelope));
    }

    /** Called on every instance for every message published to Redis. */
    public synchronized void deliver(Envelope e) {
        for (Client c : clients.values()) {
            if (!c.matchId.equals(e.matchId())) continue;
            if (e.seq() == 0) send(c, e.json());
            else if (e.seq() > c.last + 1) replay(c);          // fill any gap from the database
            else if (e.seq() == c.last + 1) { send(c, e.json()); c.last = e.seq(); }
        }
    }

    private void replay(Client c) {
        for (Ball b : balls.findByMatchIdAndSeqGreaterThanOrderBySeq(c.matchId, c.last)) {
            send(c, json.writeValueAsString(b));
            c.last = b.seq;
        }
    }

    private void send(Client c, String text) {
        c.out.execute(() -> {
            try { c.session.sendMessage(new TextMessage(text)); }
            catch (Exception e) {
                try { c.session.close(); } catch (Exception ignored) {}
            }
        });
    }

    @Override
    public synchronized void afterConnectionClosed(WebSocketSession s, CloseStatus status) {
        Client c = clients.remove(s.getId());
        if (c != null) c.out.shutdown();
    }
}
