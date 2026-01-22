package com.mcp.mysql.app.mcp;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mcp.mysql.application.dto.QueryRequest;
import com.mcp.mysql.application.dto.QueryResponse;
import com.mcp.mysql.application.service.QueryService;
import com.mcp.mysql.domain.QueryPolicy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * MCP JSON-RPC 消息处理器
 * 处理各种 MCP 协议方法调用
 */
@Component
public class McpJsonRpcHandler {

    private static final Logger log = LoggerFactory.getLogger(McpJsonRpcHandler.class);

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final QueryService queryService;
    private final QueryPolicy queryPolicy;

    public McpJsonRpcHandler(QueryService queryService, QueryPolicy queryPolicy) {
        this.queryService = queryService;
        this.queryPolicy = queryPolicy;
    }

    /**
     * 处理 JSON-RPC 请求
     */
    public Object handleRequest(McpMessage.Request request) {
        try {
            log.debug("Handling MCP request: {} - {}", request.getMethod(), request.getParams());

            return switch (request.getMethod()) {
                case "initialize" -> handleInitialize(request);
                case "tools/list" -> handleToolsList(request);
                case "tools/call" -> handleToolsCall(request);
                case "resources/list" -> handleResourcesList(request);
                case "prompts/list" -> handlePromptsList(request);
                default -> handleError(request.getId(), -32601, "Method not found: " + request.getMethod());
            };

        } catch (Exception e) {
            log.error("Error handling request", e);
            return handleError(request.getId(), -32603, "Internal error: " + e.getMessage());
        }
    }

    /**
     * initialize - 初始化握手
     */
    private Object handleInitialize(McpMessage.Request request) {
        Map<String, Object> params = request.getParams();

        // 记录完整的 params 用于调试
        log.debug("Initialize params: {}", params);

        String clientName = "unknown";
        String clientVersion = "unknown";

        if (params != null) {
            // 尝试获取 client info
            Object protocolVersion = params.get("protocolVersion");
            Object capabilities = params.get("capabilities");
            Object clientInfo = params.get("clientInfo");

            if (clientInfo instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> info = (Map<String, Object>) clientInfo;
                clientName = info.get("name") != null ? info.get("name").toString() : clientName;
                clientVersion = info.get("version") != null ? info.get("version").toString() : clientVersion;
            } else {
                // 直接从 params 获取
                clientName = params.get("name") != null ? params.get("name").toString() : clientName;
                clientVersion = params.get("version") != null ? params.get("version").toString() : clientVersion;
            }
        }

        log.info("Client connected: {} {}", clientName, clientVersion);

        Map<String, Object> capabilities = Map.of(
                "tools", Map.of(),
                "resources", Map.of(),
                "prompts", Map.of()
        );

        Map<String, Object> serverInfo = Map.of(
                "name", "mysql-query-server",
                "version", "1.0.0"
        );

        return McpMessage.Response.builder()
                .id(request.getId())
                .result(Map.of(
                        "protocolVersion", "2024-11-05",
                        "capabilities", capabilities,
                        "serverInfo", serverInfo
                ))
                .build();
    }

    /**
     * tools/list - 列出可用工具
     */
    private Object handleToolsList(McpMessage.Request request) {
        String description = """
                Execute a read-only validated SQL SELECT query on MySQL.

                Rules:
                - Only SELECT statements are allowed
                - Must comply with whitelist table restrictions (if configured)
                - Maximum rows: %d
                - Maximum execution time: %dms
                - Sensitive fields are automatically masked

                Parameters:
                - sql: A single SELECT SQL statement (required)
                - params: Named parameters as key-value pairs (optional)
                - limit: Maximum rows to return, default: 100, max: %d (optional)
                """.formatted(
                queryPolicy.getMaxRows(),
                queryPolicy.getMaxExecutionTimeMs(),
                queryPolicy.getMaxRows()
        );

        Map<String, Object> inputSchema = Map.of(
                "type", "object",
                "properties", Map.of(
                        "sql", Map.of(
                                "type", "string",
                                "description", "A single SELECT SQL statement"
                        ),
                        "params", Map.of(
                                "type", "object",
                                "additionalProperties", true,
                                "description", "Named parameters for the SQL query"
                        ),
                        "limit", Map.of(
                                "type", "integer",
                                "description", "Maximum rows to return",
                                "default", 100,
                                "maximum", queryPolicy.getMaxRows()
                        )
                ),
                "required", List.of("sql")
        );

        return McpMessage.Response.builder()
                .id(request.getId())
                .result(Map.of(
                        "tools", List.of(
                                Map.of(
                                        "name", "mysql_query_sql",
                                        "description", description,
                                        "inputSchema", inputSchema
                                )
                        )
                ))
                .build();
    }

    /**
     * tools/call - 调用工具
     */
    private Object handleToolsCall(McpMessage.Request request) {
        try {
            Map<String, Object> requestParams = request.getParams();
            if (requestParams == null) {
                return handleError(request.getId(), -32602, "Invalid params: missing params");
            }

            Object nameObj = requestParams.get("name");
            if (!(nameObj instanceof String toolName)) {
                return handleError(request.getId(), -32602, "Invalid params: tool name is required");
            }

            Object argumentsObj = requestParams.get("arguments");
            if (!(argumentsObj instanceof Map)) {
                return handleError(request.getId(), -32602, "Invalid params: arguments must be an object");
            }

            @SuppressWarnings("unchecked")
            Map<String, Object> params = (Map<String, Object>) argumentsObj;

            if (!"mysql_query_sql".equals(toolName)) {
                return handleError(request.getId(), -32602, "Unknown tool: " + toolName);
            }

            // 解析参数
            Object sqlObj = params.get("sql");
            if (!(sqlObj instanceof String sql) || sql.isBlank()) {
                return handleError(request.getId(), -32602, "Invalid params: sql is required");
            }
            @SuppressWarnings("unchecked")
            Map<String, Object> sqlParams = params.get("params") != null
                    ? (Map<String, Object>) params.get("params")
                    : Map.of();
            Object limitObj = params.get("limit");
            int limit = limitObj != null ? ((Number) limitObj).intValue() : 100;

            // 执行查询
            QueryRequest queryRequest = new QueryRequest();
            queryRequest.setSql(sql);
            queryRequest.setParams(sqlParams);
            queryRequest.setLimit(limit);

            QueryResponse response = queryService.executeQuery(queryRequest);

            // 格式化结果为文本
            String resultText = formatQueryResult(response);

            return McpMessage.Response.builder()
                    .id(request.getId())
                    .result(Map.of(
                            "content", List.of(
                                    Map.of(
                                            "type", "text",
                                            "text", resultText
                                    )
                            )
                    ))
                    .build();

        } catch (Exception e) {
            log.error("Error executing tool", e);
            return handleError(request.getId(), -32603, "Tool execution error: " + e.getMessage());
        }
    }

    /**
     * resources/list - 列出可用资源
     */
    private Object handleResourcesList(McpMessage.Request request) {
        return McpMessage.Response.builder()
                .id(request.getId())
                .result(Map.of("resources", List.of()))
                .build();
    }

    /**
     * prompts/list - 列出可用提示
     */
    private Object handlePromptsList(McpMessage.Request request) {
        return McpMessage.Response.builder()
                .id(request.getId())
                .result(Map.of("prompts", List.of()))
                .build();
    }

    /**
     * 格式化查询结果为文本
     */
    private String formatQueryResult(QueryResponse response) {
        StringBuilder sb = new StringBuilder();
        sb.append("Query executed successfully\n");
        sb.append("Columns: ").append(response.getColumns()).append("\n");
        sb.append("Rows returned: ").append(response.getRowCount()).append("\n");
        sb.append("Execution time: ").append(response.getExecutionTimeMs()).append("ms\n\n");

        if (response.getRows() != null && !response.getRows().isEmpty()) {
            sb.append("Data:\n");
            for (Map<String, Object> row : response.getRows()) {
                sb.append("  ").append(row).append("\n");
            }
        }

        return sb.toString();
    }

    /**
     * 构建错误响应
     */
    private Object handleError(Object id, int code, String message) {
        return McpMessage.Response.builder()
                .id(id)
                .error(McpMessage.Error.builder()
                        .code(code)
                        .message(message)
                        .build())
                .build();
    }
}
