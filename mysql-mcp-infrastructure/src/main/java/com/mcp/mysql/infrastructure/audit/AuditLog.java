package com.mcp.mysql.infrastructure.audit;

import java.time.LocalDateTime;

/**
 * 审计日志记录
 * Infrastructure Layer
 */
public class AuditLog {

    private final LocalDateTime timestamp;
    private final String sql;
    private final String params;
    private final int rowCount;
    private final long executionTimeMs;
    private final boolean success;
    private final String errorMessage;

    private AuditLog(Builder builder) {
        this.timestamp = builder.timestamp;
        this.sql = builder.sql;
        this.params = builder.params;
        this.rowCount = builder.rowCount;
        this.executionTimeMs = builder.executionTimeMs;
        this.success = builder.success;
        this.errorMessage = builder.errorMessage;
    }

    public static Builder builder() {
        return new Builder();
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public String getSql() {
        return sql;
    }

    public String getParams() {
        return params;
    }

    public int getRowCount() {
        return rowCount;
    }

    public long getExecutionTimeMs() {
        return executionTimeMs;
    }

    public boolean isSuccess() {
        return success;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public static class Builder {
        private LocalDateTime timestamp = LocalDateTime.now();
        private String sql;
        private String params;
        private int rowCount;
        private long executionTimeMs;
        private boolean success;
        private String errorMessage;

        public Builder sql(String sql) {
            this.sql = sql;
            return this;
        }

        public Builder params(String params) {
            this.params = params;
            return this;
        }

        public Builder rowCount(int rowCount) {
            this.rowCount = rowCount;
            return this;
        }

        public Builder executionTimeMs(long executionTimeMs) {
            this.executionTimeMs = executionTimeMs;
            return this;
        }

        public Builder success(boolean success) {
            this.success = success;
            return this;
        }

        public Builder errorMessage(String errorMessage) {
            this.errorMessage = errorMessage;
            return this;
        }

        public AuditLog build() {
            return new AuditLog(this);
        }
    }
}
