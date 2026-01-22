package com.mcp.mysql.application.service;

/**
 * 无效 SQL 异常
 * Application Layer
 */
public class InvalidSqlException extends RuntimeException {

    public InvalidSqlException(String message) {
        super(message);
    }
}
