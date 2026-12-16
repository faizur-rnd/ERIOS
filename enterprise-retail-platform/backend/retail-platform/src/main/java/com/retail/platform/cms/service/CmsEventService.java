package com.retail.platform.cms.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
@Slf4j
public class CmsEventService {

    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();

    public SseEmitter subscribe() {
        SseEmitter emitter = new SseEmitter(0L);
        emitters.add(emitter);
        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(() -> emitters.remove(emitter));
        emitter.onError(ex -> emitters.remove(emitter));
        try {
            emitter.send(SseEmitter.event()
                .name("connected")
                .data(Map.of("status", "connected", "timestamp", Instant.now().toString())));
        } catch (IOException ex) {
            emitters.remove(emitter);
        }
        return emitter;
    }

    public void publishContentUpdate(String entityType, UUID entityId, String eventType) {
        if (emitters.isEmpty()) {
            return;
        }
        Map<String, Object> payload = Map.of(
            "entityType", entityType,
            "entityId", entityId != null ? entityId.toString() : "",
            "eventType", eventType,
            "timestamp", Instant.now().toString()
        );
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event().name("content-update").data(payload));
            } catch (IOException ex) {
                emitters.remove(emitter);
                log.debug("Removed stale CMS SSE subscriber: {}", ex.getMessage());
            }
        }
    }
}
