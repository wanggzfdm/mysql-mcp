package com.mcp.mysql.app.mcp;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import java.util.UUID;

/**
 * MCP 协议 HTTP 控制器
 * 提供 SSE 和消息端点
 */
@RestController
@RequestMapping("/mcp")
public class McpController {

    private static final Logger log = LoggerFactory.getLogger(McpController.class);

    private final McpSseHandler sseHandler;
    private final McpJsonRpcHandler jsonRpcHandler;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public McpController(McpSseHandler sseHandler, McpJsonRpcHandler jsonRpcHandler) {
        this.sseHandler = sseHandler;
        this.jsonRpcHandler = jsonRpcHandler;
    }

    /**
     * SSE 端点 - 建立 SSE 连接
     * 客户端通过此端点订阅事件
     */
    @GetMapping(value = "/sse", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter connectSse(@RequestParam(defaultValue = "default") String sessionId,
                                 HttpServletRequest request) {
        if ("default".equals(sessionId)) {
            sessionId = UUID.randomUUID().toString();
        }

        log.debug("SSE connection request from client: {}", sessionId);
        String clientKey = getClientKey(request);
        return sseHandler.createEmitter(sessionId, clientKey);
    }

    /**
     * 消息端点 - 接收 JSON-RPC 请求
     * 客户端通过 SSE 端点建立连接后，发送请求到此端点
     */
    @PostMapping("/messages")
    public ResponseEntity<?> handleMessage(
            @RequestBody String requestBody,
            @RequestParam(required = false) String sessionId,
            @RequestHeader(value = "Mcp-Session-Id", required = false) String sessionIdHeader,
            @RequestHeader(value = "X-Session-Id", required = false) String sessionIdHeaderAlt,
            HttpServletRequest httpRequest) {
        try {
            log.debug("Received message: {}", requestBody);

            // 解析 JSON-RPC 请求
            McpMessage.Request request = objectMapper.readValue(requestBody, McpMessage.Request.class);

            // 获取 sessionId（如果有的话）
            if (request.getParams() != null) {
                Object sessionIdObj = request.getParams().get("__sessionId");
                if (sessionIdObj != null) {
                    sessionId = sessionIdObj.toString();
                }
            }
            if (sessionId == null || sessionId.isBlank()) {
                sessionId = sessionIdHeader;
            }
            if (sessionId == null || sessionId.isBlank()) {
                sessionId = sessionIdHeaderAlt;
            }
            if (sessionId == null || sessionId.isBlank()) {
                sessionId = sseHandler.getSessionIdForClient(getClientKey(httpRequest));
            }

            // 处理请求
            Object response = jsonRpcHandler.handleRequest(request);

            // 如果有 SSE 连接，发送响应
            if (sessionId != null) {
                sseHandler.sendMessage(sessionId, response);
            } else {
                String singleSessionId = sseHandler.getSingleSessionId();
                if (singleSessionId != null) {
                    sseHandler.sendMessage(singleSessionId, response);
                }
            }

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Error handling message", e);
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "Invalid request",
                    "message", e.getMessage()
            ));
        }
    }

    private String getClientKey(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    /**
     * 健康检查
     */
    @GetMapping("/health")
    public ResponseEntity<?> health() {
        return ResponseEntity.ok(Map.of(
                "status", "healthy",
                "activeConnections", sseHandler.getActiveConnectionCount(),
                "protocol", "MCP",
                "version", "2024-11-05"
        ));
    }
}
