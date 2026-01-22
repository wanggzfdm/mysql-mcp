package com.mcp.mysql.infrastructure.repository;

/**
 * 查询执行异常
 * Infrastructure Layer
 */
public class QueryExecutionException extends RuntimeException {

    public QueryExecutionException(String message) {
        super(message);
    }

    public QueryExecutionException(String message, Throwable cause) {
        super(message, cause);
    }
}
