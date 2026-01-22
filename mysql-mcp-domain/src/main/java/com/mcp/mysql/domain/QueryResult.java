package com.mcp.mysql.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 查询结果领域模型
 * Domain Layer - 无外部依赖
 */
public class QueryResult {

    private final List<String> columns;
    private final List<Row> rows;
    private final int rowCount;
    private final long executionTimeMs;

    private QueryResult(Builder builder) {
        this.columns = Collections.unmodifiableList(new ArrayList<>(builder.columns));
        this.rows = Collections.unmodifiableList(new ArrayList<>(builder.rows));
        this.rowCount = builder.rowCount;
        this.executionTimeMs = builder.executionTimeMs;
    }

    public List<String> getColumns() {
        return columns;
    }

    public List<Row> getRows() {
        return rows;
    }

    public int getRowCount() {
        return rowCount;
    }

    public long getExecutionTimeMs() {
        return executionTimeMs;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private List<String> columns = new ArrayList<>();
        private List<Row> rows = new ArrayList<>();
        private int rowCount;
        private long executionTimeMs;

        public Builder columns(List<String> columns) {
            this.columns = columns;
            return this;
        }

        public Builder rows(List<Row> rows) {
            this.rows = rows;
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

        public QueryResult build() {
            return new QueryResult(this);
        }
    }

    public static class Row {
        private final List<Object> values;

        public Row(List<Object> values) {
            this.values = Collections.unmodifiableList(new ArrayList<>(values));
        }

        public List<Object> getValues() {
            return values;
        }
    }
}
