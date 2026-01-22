package com.mcp.mysql.app.mcp;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * MCP SSE 连接管理器
 * 处理 Server-Sent Events 连接
 */
@Component
public class McpSseHandler {

    private static final Logger log = LoggerFactory.getLogger(McpSseHandler.class);

    private final Map<String, SseEmitter> emitters = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper = new ObjectMapper();
    private volatile String latestSessionId;
    private final Map<String, String> latestSessionByClient = new ConcurrentHashMap<>();

    /**
     * 创建新的 SSE 连接
     */
    public SseEmitter createEmitter(String sessionId, String clientKey) {
        // 超时时间：30分钟
        SseEmitter emitter = new SseEmitter(30 * 60 * 1000L);

        if (clientKey != null && !clientKey.isBlank()) {
            String previousSessionId = latestSessionByClient.get(clientKey);
            if (previousSessionId != null && !previousSessionId.equals(sessionId)) {
                SseEmitter previous = emitters.get(previousSessionId);
                if (previous != null) {
                    try {
                        previous.complete();
                    } catch (Exception ignored) {
                        // Best-effort cleanup for prior connection.
                    }
                    emitters.remove(previousSessionId);
                    removeClientMapping(previousSessionId);
                }
            }
        }

        SseEmitter existing = emitters.get(sessionId);
        if (existing != null) {
            try {
                existing.complete();
            } catch (Exception ignored) {
                // Best-effort cleanup for stale connections.
            }
            emitters.remove(sessionId);
        }

        // 先设置回调
        final String finalSessionId = sessionId;
        emitter.onCompletion(() -> {
            log.debug("SSE connection completed: {}", finalSessionId);
            emitters.remove(finalSessionId);
            removeClientMapping(finalSessionId);
        });

        emitter.onTimeout(() -> {
            log.debug("SSE connection timeout: {}", finalSessionId);
            emitters.remove(finalSessionId);
            removeClientMapping(finalSessionId);
            emitter.complete();
        });

        emitter.onError((e) -> {
            log.error("SSE connection error: {}", finalSessionId, e);
            emitters.remove(finalSessionId);
            removeClientMapping(finalSessionId);
        });

        // 先加入 map，再发送事件
        emitters.put(sessionId, emitter);
        latestSessionId = sessionId;
        if (clientKey != null && !clientKey.isBlank()) {
            latestSessionByClient.put(clientKey, sessionId);
        }

        // 发送 endpoint 事件
        try {
            emitter.send(SseEmitter.event()
                    .name("endpoint")
                    .data("/mcp/messages"));
            log.debug("SSE endpoint event sent: {}", sessionId);
        } catch (IOException e) {
            log.error("Failed to send endpoint event: {}", sessionId, e);
            // 发送失败不影响连接，继续返回 emitter
        }

        log.debug("SSE connection created: {}", sessionId);
        return emitter;
    }

    /**
     * 发送事件到指定客户端
     */
    public void sendEvent(String sessionId, String eventName, Object data) {
        SseEmitter emitter = emitters.get(sessionId);
        if (emitter != null) {
            try {
                if (data instanceof String) {
                    emitter.send(SseEmitter.event().name(eventName).data(data));
                } else {
                    String jsonData = objectMapper.writeValueAsString(data);
                    emitter.send(SseEmitter.event()
                            .name(eventName)
                            .data(jsonData, MediaType.APPLICATION_JSON));
                }
            } catch (IOException e) {
                log.error("Failed to send SSE event: {}", sessionId, e);
                emitters.remove(sessionId);
            }
        }
    }

    /**
     * 发送 JSON-RPC 消息
     */
    public void sendMessage(String sessionId, Object message) {
        SseEmitter emitter = emitters.get(sessionId);
        if (emitter != null) {
            try {
                String jsonData = objectMapper.writeValueAsString(message);
                emitter.send(SseEmitter.event()
                        .name("message")
                        .data(jsonData, MediaType.APPLICATION_JSON));
            } catch (IOException e) {
                log.error("Failed to send SSE message: {}", sessionId, e);
                emitters.remove(sessionId);
                removeClientMapping(sessionId);
            }
        }
    }

    /**
     * 获取指定客户端最近的 sessionId
     */
    public String getSessionIdForClient(String clientKey) {
        return latestSessionByClient.get(clientKey);
    }

    /**
     * 获取活跃连接数
     */
    public int getActiveConnectionCount() {
        return emitters.size();
    }

    /**
     * 单连接场景下，返回唯一 sessionId
     */
    public String getSingleSessionId() {
        if (emitters.size() != 1) {
            return null;
        }
        return emitters.keySet().iterator().next();
    }

    public String getLatestSessionId() {
        return latestSessionId;
    }

    private void removeClientMapping(String sessionId) {
        latestSessionByClient.entrySet().removeIf(entry -> sessionId.equals(entry.getValue()));
    }
}
