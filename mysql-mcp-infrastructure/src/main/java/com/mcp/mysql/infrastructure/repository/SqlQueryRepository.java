package com.mcp.mysql.infrastructure.repository;

import com.mcp.mysql.domain.QueryResult;
import com.baomidou.mybatisplus.extension.toolkit.SqlRunner;
import com.mcp.mysql.infrastructure.audit.AuditLog;
import com.mcp.mysql.infrastructure.audit.AuditLogger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * SQL 查询仓储
 * Infrastructure Layer
 */
@Repository
public class SqlQueryRepository {

    private static final Logger log = LoggerFactory.getLogger(SqlQueryRepository.class);

    private final AuditLogger auditLogger;

    public SqlQueryRepository(AuditLogger auditLogger) {
        this.auditLogger = auditLogger;
    }

    @Transactional(readOnly = true)
    public QueryResult executeQuery(String sql, Map<String, Object> params, int limit) {
        long startTime = System.currentTimeMillis();
        String limitedSql = applyLimit(sql, limit);

        try {
            ParsedSql parsedSql = parseNamedParameters(limitedSql, params);
            List<Map<String, Object>> rows = executeSelect(parsedSql);

            long executionTime = System.currentTimeMillis() - startTime;

            QueryResult result = QueryResult.builder()
                    .columns(extractColumns(rows))
                    .rows(extractRows(rows))
                    .rowCount(rows.size())
                    .executionTimeMs(executionTime)
                    .build();

            auditLogger.logQuery(AuditLog.builder()
                    .sql(sql)
                    .params(params != null ? params.toString() : "{}")
                    .rowCount(rows.size())
                    .executionTimeMs(executionTime)
                    .success(true)
                    .build());

            return result;

        } catch (Exception e) {
            long executionTime = System.currentTimeMillis() - startTime;

            auditLogger.logQuery(AuditLog.builder()
                    .sql(sql)
                    .params(params != null ? params.toString() : "{}")
                    .executionTimeMs(executionTime)
                    .success(false)
                    .errorMessage(e.getMessage())
                    .build());

            throw new QueryExecutionException("Failed to execute query: " + e.getMessage(), e);
        }
    }

    private String applyLimit(String sql, int limit) {
        String trimmedSql = sql.trim();
        String upperSql = trimmedSql.toUpperCase();

        if (upperSql.contains(" LIMIT ")) {
            int limitIndex = upperSql.lastIndexOf(" LIMIT ");
            return trimmedSql.substring(0, limitIndex) + " LIMIT " + limit;
        }

        return trimmedSql + " LIMIT " + limit;
    }

    private List<String> extractColumns(List<Map<String, Object>> rows) {
        return rows.isEmpty() ? List.of() : List.copyOf(rows.get(0).keySet());
    }

    private List<QueryResult.Row> extractRows(List<Map<String, Object>> rows) {
        return rows.stream()
                .map(row -> new QueryResult.Row(List.copyOf(row.values())))
                .toList();
    }

    private List<Map<String, Object>> executeSelect(ParsedSql parsedSql) {
        if (parsedSql.params().isEmpty()) {
            return SqlRunner.db().selectList(parsedSql.sql());
        }
        return SqlRunner.db().selectList(parsedSql.sql(), parsedSql.params().toArray());
    }

    private ParsedSql parseNamedParameters(String sql, Map<String, Object> params) {
        Map<String, Object> safeParams = params != null ? params : Map.of();

        StringBuilder parsed = new StringBuilder();
        List<Object> values = new ArrayList<>();
        boolean inSingleQuote = false;
        boolean inDoubleQuote = false;

        for (int i = 0; i < sql.length(); i++) {
            char c = sql.charAt(i);

            if (c == '\'' && !inDoubleQuote) {
                if (inSingleQuote && i + 1 < sql.length() && sql.charAt(i + 1) == '\'') {
                    parsed.append("''");
                    i++;
                    continue;
                }
                inSingleQuote = !inSingleQuote;
                parsed.append(c);
                continue;
            }

            if (c == '"' && !inSingleQuote) {
                if (inDoubleQuote && i + 1 < sql.length() && sql.charAt(i + 1) == '"') {
                    parsed.append("\"\"");
                    i++;
                    continue;
                }
                inDoubleQuote = !inDoubleQuote;
                parsed.append(c);
                continue;
            }

            if (!inSingleQuote && !inDoubleQuote && c == ':' && i + 1 < sql.length()
                    && isIdentifierStart(sql.charAt(i + 1))) {
                int j = i + 1;
                while (j < sql.length() && isIdentifierPart(sql.charAt(j))) {
                    j++;
                }
                String name = sql.substring(i + 1, j);
                if (!safeParams.containsKey(name)) {
                    throw new IllegalArgumentException("Missing SQL parameter: " + name);
                }
                values.add(safeParams.get(name));
                parsed.append('?');
                i = j - 1;
                continue;
            }

            parsed.append(c);
        }

        return new ParsedSql(parsed.toString(), values);
    }

    private boolean isIdentifierStart(char c) {
        return Character.isLetter(c) || c == '_';
    }

    private boolean isIdentifierPart(char c) {
        return Character.isLetterOrDigit(c) || c == '_';
    }

    private record ParsedSql(String sql, List<Object> params) {
    }
}
