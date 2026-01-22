# MCP MySQL Server

基于 Spring Boot 的 MySQL 查询服务，为 AI Agent 提供安全、规范的数据库访问能力。

## 项目特性

- **REST API 接口**: 提供 HTTP API 用于查询 MySQL 数据库
- **只读查询**: 仅支持 SELECT 查询，禁止写操作
- **安全校验**: SQL 白名单、关键字过滤、敏感字段脱敏
- **DDD 架构**: 严格的多模块四层分层架构（domain/infrastructure/application/app）
- **审计日志**: 完整的查询执行日志记录

## 技术栈

- Java 17+
- Spring Boot 3.3.0
- MySQL 8.x

## 项目结构

```
java-mcp/
├── pom.xml                                          # 父 POM
│
├── mysql-mcp-domain/                                # Domain 模块（无外部依赖）
│   └── src/main/java/com/mcp/mysql/domain/
│       ├── AllowedTableRegistry.java
│       ├── QueryPolicy.java
│       ├── QueryResult.java
│       ├── SensitiveFieldMasker.java
│       ├── SqlValidationResult.java
│       └── SqlValidator.java
│
├── mysql-mcp-infrastructure/                        # Infrastructure 模块
│   └── src/main/java/com/mcp/mysql/infrastructure/
│       ├── audit/
│       ├── config/
│       └── repository/
│
├── mysql-mcp-application/                           # Application 模块
│   └── src/main/java/com/mcp/mysql/application/
│       ├── dto/
│       └── service/
│
└── mysql-mcp-app/                                   # App 模块（主启动）
    ├── src/main/java/com/mcp/mysql/app/
    │   ├── DomainConfig.java
    │   ├── McpMysqlApplication.java
    │   └── McpMysqlTools.java
    └── src/main/resources/
        ├── application.yml
        └── application-dev.yml
```

## 模块依赖关系

```
app → application → infrastructure
              ↓           ↓
           domain ←───────┘
```

- **domain**: 纯业务逻辑，无任何外部依赖
- **infrastructure**: 数据库访问、审计日志（依赖 domain）
- **application**: 用例编排、DTO（依赖 domain + infrastructure）
- **app**: HTTP API 接口、Spring Boot 启动（依赖 application）

## 快速开始

### 1. 配置数据库

编辑 `mysql-mcp-app/src/main/resources/application.yml`:

```yaml
mysql:
  datasource:
    url: jdbc:mysql://localhost:3306/your_database?useSSL=false&serverTimezone=UTC
    username: your_username
    password: your_password
```

### 2. 配置白名单（可选）

```yaml
mcp:
  query:
    allowed-tables:
      - users
      - products
      - orders
```

### 3. 构建运行

```bash
# 构建
mvn clean package

# 运行
java -jar mysql-mcp-app/target/mysql-mcp-app-1.0.0.jar
```

服务启动后监听 `http://localhost:8080`

## API 接口

### POST /api/mysql/query

执行受控的 SQL SELECT 查询。

**请求示例：**

```bash
curl -X POST http://localhost:8080/api/mysql/query \
  -H "Content-Type: application/json" \
  -d '{
    "sql": "SELECT id, name FROM users WHERE status = :status",
    "params": {
      "status": "ACTIVE"
    },
    "limit": 50
  }'
```

**响应格式：**

```json
{
  "columns": ["id", "name"],
  "rows": [
    { "id": 1, "name": "Alice" },
    { "id": 2, "name": "Bob" }
  ],
  "rowCount": 2,
  "executionTimeMs": 12
}
```

### POST /api/mysql/info

获取服务器信息和可用工具。

```bash
curl -X POST http://localhost:8080/api/mysql/info
```

## 安全规则

### 允许的 SQL 关键字

- SELECT
- WHERE
- JOIN（白名单表）
- GROUP BY
- ORDER BY
- LIMIT

### 禁止的 SQL 关键字

- INSERT / UPDATE / DELETE
- DROP / ALTER / CREATE / TRUNCATE
- 多语句（`;`）
- 注释（`--`, `/* */`）
- 危险函数（SLEEP, BENCHMARK, LOAD_FILE）

### 禁止访问的数据库

- information_schema
- mysql
- sys
- performance_schema

## 配置说明

| 配置项 | 默认值 | 说明 |
|--------|--------|------|
| mcp.query.policy.max-rows | 500 | 单次查询最大返回行数 |
| mcp.query.policy.max-execution-time-ms | 3000 | 单次查询最大执行时间 |
| mcp.query.policy.enable-sensitive-masking | true | 是否启用敏感字段脱敏 |
| server.port | 8080 | HTTP 服务端口 |

## 敏感字段脱敏

以下字段会自动脱敏（显示为 `****`）：

- password, passwd, pwd
- secret, token, api_key
- access_token, refresh_token
- private_key, auth, credential
- ssn, social_security
- credit_card, card_number
- id_card, identity_card

## 审计日志

所有查询都会记录审计日志，包括：

- SQL 语句
- 查询参数（脱敏后）
- 返回行数
- 执行时间
- 执行状态

## MCP 适配说明

当前版本提供 REST API 接口。如需适配 MCP 协议：

1. **stdio 传输**: 可以基于当前 API 添加 stdio 消息处理
2. **HTTP 传输**: 可直接使用当前 REST API
3. **MCP SDK**: 等待 Spring AI MCP Server 稳定后集成

## MCP 调用说明（SSE）

本项目通过 SSE + JSON-RPC 提供 MCP 协议接口，不支持直接发送纯 SQL JSON。

### 建立 SSE 连接

```
GET http://localhost:11890/mcp/sse
```

服务会返回一个 `endpoint` 事件，内容如下：

```
event: endpoint
data: /mcp/messages
```

### 发送 JSON-RPC 请求

客户端需要按 MCP JSON-RPC 结构调用工具，示例：

```json
{
  "jsonrpc": "2.0",
  "id": 1,
  "method": "tools/call",
  "params": {
    "name": "mysql_query_sql",
    "arguments": {
      "sql": "SELECT * FROM user",
      "limit": 100
    }
  }
}
```

发送方式（任选一种传递 sessionId）：

- `POST http://localhost:11890/mcp/messages?sessionId=...`
- 或设置 Header: `Mcp-Session-Id: ...`
- 或在 `params` 内增加 `__sessionId`

如果客户端不传 sessionId，服务会回推到最新建立的 SSE 连接（适合单客户端场景）。

**错误示例（不被支持）**：

```json
{
  "sql": "SELECT * FROM user"
}
```

### curl 示例（完整流程）

1) 建立 SSE 连接（获取 sessionId）：

```bash
curl -N http://localhost:11890/mcp/sse
```

2) 发送 MCP 工具调用：

```bash
curl -X POST "http://localhost:11890/mcp/messages?sessionId=<sessionId>" \
  -H "Content-Type: application/json" \
  -d '{
    "jsonrpc": "2.0",
    "id": 1,
    "method": "tools/call",
    "params": {
      "name": "mysql_query_sql",
      "arguments": {
        "sql": "SELECT * FROM user",
        "limit": 100
      }
    }
  }'
```

### 参数错误响应示例

当参数缺失或类型错误时，服务返回 JSON-RPC 错误（`-32602 Invalid params`），例如：

```json
{
  "jsonrpc": "2.0",
  "id": 1,
  "error": {
    "code": -32602,
    "message": "Invalid params: sql is required"
  }
}
```

## 许可证

MIT License
