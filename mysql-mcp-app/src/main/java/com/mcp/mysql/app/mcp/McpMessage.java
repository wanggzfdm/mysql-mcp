package com.mcp.mysql.app.mcp;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.Map;

/**
 * MCP JSON-RPC 消息模型
 */
public class McpMessage {

    /**
     * JSON-RPC 请求
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Request {
        @JsonProperty("jsonrpc")
        private final String jsonrpc = "2.0";

        @JsonProperty("id")
        private final Object id;

        @JsonProperty("method")
        private final String method;

        @JsonProperty("params")
        private final Map<String, Object> params;

        @JsonCreator
        public Request(
                @JsonProperty("id") Object id,
                @JsonProperty("method") String method,
                @JsonProperty("params") Map<String, Object> params) {
            this.id = id;
            this.method = method;
            this.params = params;
        }

        public String getJsonrpc() {
            return jsonrpc;
        }

        public Object getId() {
            return id;
        }

        public String getMethod() {
            return method;
        }

        public Map<String, Object> getParams() {
            return params;
        }
    }

    /**
     * JSON-RPC 响应
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Response {
        @JsonProperty("jsonrpc")
        private final String jsonrpc = "2.0";

        @JsonProperty("id")
        private final Object id;

        @JsonProperty("result")
        private final Object result;

        @JsonProperty("error")
        private final Error error;

        public Response(Object id, Object result, Error error) {
            this.id = id;
            this.result = result;
            this.error = error;
        }

        public String getJsonrpc() {
            return jsonrpc;
        }

        public Object getId() {
            return id;
        }

        public Object getResult() {
            return result;
        }

        public Error getError() {
            return error;
        }

        public static Builder builder() {
            return new Builder();
        }

        public static class Builder {
            private Object id;
            private Object result;
            private Error error;

            public Builder id(Object id) {
                this.id = id;
                return this;
            }

            public Builder result(Object result) {
                this.result = result;
                return this;
            }

            public Builder error(Error error) {
                this.error = error;
                return this;
            }

            public Response build() {
                return new Response(id, result, error);
            }
        }
    }

    /**
     * JSON-RPC 错误
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Error {
        @JsonProperty("code")
        private final int code;

        @JsonProperty("message")
        private final String message;

        @JsonProperty("data")
        private final Object data;

        public Error(int code, String message, Object data) {
            this.code = code;
            this.message = message;
            this.data = data;
        }

        public int getCode() {
            return code;
        }

        public String getMessage() {
            return message;
        }

        public Object getData() {
            return data;
        }

        public static Builder builder() {
            return new Builder();
        }

        public static class Builder {
            private int code;
            private String message;
            private Object data;

            public Builder code(int code) {
                this.code = code;
                return this;
            }

            public Builder message(String message) {
                this.message = message;
                return this;
            }

            public Builder data(Object data) {
                this.data = data;
                return this;
            }

            public Error build() {
                return new Error(code, message, data);
            }
        }
    }

    /**
     * Tool 定义
     */
    public static class Tool {
        private final String name;
        private final String description;
        private final Map<String, Object> inputSchema;

        public Tool(String name, String description, Map<String, Object> inputSchema) {
            this.name = name;
            this.description = description;
            this.inputSchema = inputSchema;
        }

        public String getName() {
            return name;
        }

        public String getDescription() {
            return description;
        }

        public Map<String, Object> getInputSchema() {
            return inputSchema;
        }
    }

    /**
     * Server 信息
     */
    public static class ServerInfo {
        private final String name;
        private final String version;
        private final String protocolVersion = "2024-11-05";

        public ServerInfo(String name, String version) {
            this.name = name;
            this.version = version;
        }

        public String getName() {
            return name;
        }

        public String getVersion() {
            return version;
        }

        public String getProtocolVersion() {
            return protocolVersion;
        }

        public static Builder builder() {
            return new Builder();
        }

        public static class Builder {
            private String name;
            private String version;

            public Builder name(String name) {
                this.name = name;
                return this;
            }

            public Builder version(String version) {
                this.version = version;
                return this;
            }

            public ServerInfo build() {
                return new ServerInfo(name, version);
            }
        }
    }

    /**
     * 初始化结果
     */
    public static class InitializeResult {
        private final ServerInfo server;
        private final List<String> capabilities;

        public InitializeResult(ServerInfo server, List<String> capabilities) {
            this.server = server;
            this.capabilities = capabilities;
        }

        public ServerInfo getServer() {
            return server;
        }

        public List<String> getCapabilities() {
            return capabilities;
        }

        public static Builder builder() {
            return new Builder();
        }

        public static class Builder {
            private ServerInfo server;
            private List<String> capabilities;

            public Builder server(ServerInfo server) {
                this.server = server;
                return this;
            }

            public Builder capabilities(List<String> capabilities) {
                this.capabilities = capabilities;
                return this;
            }

            public InitializeResult build() {
                return new InitializeResult(server, capabilities);
            }
        }
    }
}
