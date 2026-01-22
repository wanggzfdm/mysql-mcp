# 基于 Spring AI 的 MCP MySQL 查询服务需求文档

## 1. 项目背景
为支持 AI Agent 通过 MCP（Model Context Protocol）安全、规范地访问业务数据库，需要实现一个基于 Spring AI 的 MCP Server，用于查询 MySQL 中的数据。该服务面向 AI Agent/IDE/自动化系统提供标准化 Tool 能力。

---

## 2. 目标与范围

### 2.1 目标
- 实现一个 **MCP Server**，可被 MCP Client 调用
- 基于 **Spring AI** 实现 Tool 注册与调用
- 提供 **结构化查询 + 受控 SQL 查询** 能力
- 架构严格遵循 **DDD 分层**
- 确保安全、可审计、可扩展

### 2.2 非目标
- 不支持任意 SQL 执行
- 不支持写操作（INSERT / UPDATE / DELETE / DDL）
- 不提供 UI / BI 界面

---

## 3. 技术栈

- Java 17+
- Spring Boot 3.x
- Spring AI（MCP Server）
- MySQL 8.x
- JDBC / NamedParameterJdbcTemplate
- MCP Transport：stdio（必选），HTTP（可扩展）

---

## 4. 架构设计（DDD 分层）

### 4.1 分层结构

```
app
 └─ MCP 协议适配、Tool 注册、DTO 映射

application
 └─ 用例编排、参数校验、限流、事务

domain
 └─ 领域模型、规则校验、安全策略（核心）

infrastructure
 └─ MySQL 访问、Repository、SQL 执行、审计日志
```

### 4.2 分层约束
- domain 层不得依赖 Spring / JDBC
- infrastructure 层不得包含业务规则
- 所有安全与校验逻辑必须在 domain 层兜底

---

## 5. MCP Tool 总览

| Tool 名称 | 描述 |
|----------|------|
| mysql_query_list | 条件列表查询 |
| mysql_query_detail | 单条记录查询 |
| mysql_query_aggregate | 聚合统计 |
| mysql_query_sql | 受控 SQL 查询（必选） |

---

## 6. Tool：mysql_query_sql

### 6.1 设计原则
- 只读（SELECT-only）
- 单条 SQL
- 强校验 + 白名单
- 可审计、可限流

---

### 6.2 Tool 定义
- Name：mysql_query_sql
- Description：Execute a read-only validated SQL SELECT query on MySQL.

---

### 6.3 输入参数（JSON Schema）

```json
{
  "type": "object",
  "properties": {
    "sql": {
      "type": "string",
      "description": "A single SELECT SQL statement"
    },
    "params": {
      "type": "object",
      "additionalProperties": {
        "type": ["string", "number", "boolean"]
      }
    },
    "limit": {
      "type": "integer",
      "default": 100,
      "maximum": 500
    }
  },
  "required": ["sql"]
}
```

---

### 6.4 SQL 校验规则（Domain）

#### 允许
- SELECT
- WHERE
- JOIN（白名单表）
- GROUP BY
- ORDER BY
- LIMIT

#### 禁止
- INSERT / UPDATE / DELETE
- DROP / ALTER / CREATE / TRUNCATE
- 多语句（`;`）
- information_schema / mysql / sys
- sleep / benchmark / load_file / outfile
- 注释（--, /* */）

---

### 6.5 输出结构

```json
{
  "columns": ["id", "name"],
  "rows": [{ "id": 1, "name": "Alice" }],
  "rowCount": 1,
  "executionTimeMs": 12
}
```

---

## 7. DDD 分层职责

### 7.1 app 层
- MCP Server 启动
- Tool 注册
- MCP 请求/响应转换
- 错误映射

### 7.2 application 层
- 参数校验
- 调用 domain 校验
- 控制返回行数
- 调用 repository
- 组装 DTO

### 7.3 domain 层
- SqlValidator
- QueryPolicy
- AllowedTableRegistry
- SensitiveFieldMasker

### 7.4 infrastructure 层
- SqlQueryRepository
- NamedParameterJdbcTemplate
- SQL 执行与审计日志

---

## 8. 安全与治理

- 只读事务
- 单次最大返回行数
- 单次最大执行时间（3s）
- SQL 与结果审计日志
- 敏感字段脱敏

---

## 9. 示例 MCP 调用

```json
{
  "name": "mysql_query_sql",
  "arguments": {
    "sql": "SELECT id, name FROM users WHERE status = :status",
    "params": {
      "status": "ACTIVE"
    },
    "limit": 50
  }
}
```

---

## 10. 交付物

- Spring Boot 项目源码
- MCP Tool 实现
- README
- 配置示例
