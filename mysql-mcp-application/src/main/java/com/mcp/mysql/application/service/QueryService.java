package com.mcp.mysql.application.service;

import com.mcp.mysql.application.dto.QueryRequest;
import com.mcp.mysql.application.dto.QueryResponse;
import com.mcp.mysql.domain.*;
import com.mcp.mysql.infrastructure.repository.SqlQueryRepository;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 查询应用服务
 * Application Layer - 用例编排
 */
@Service
public class QueryService {

    private final SqlValidator sqlValidator;
    private final QueryPolicy queryPolicy;
    private final SensitiveFieldMasker sensitiveFieldMasker;
    private final SqlQueryRepository queryRepository;

    public QueryService(SqlValidator sqlValidator,
                        QueryPolicy queryPolicy,
                        SensitiveFieldMasker sensitiveFieldMasker,
                        SqlQueryRepository queryRepository) {
        this.sqlValidator = sqlValidator;
        this.queryPolicy = queryPolicy;
        this.sensitiveFieldMasker = sensitiveFieldMasker;
        this.queryRepository = queryRepository;
    }

    public QueryResponse executeQuery(QueryRequest request) {
        // 1. 参数校验
        validateRequest(request);

        // 2. SQL 安全校验（Domain 层）
        SqlValidationResult validationResult = sqlValidator.validate(request.getSql());
        if (!validationResult.isValid()) {
            throw new InvalidSqlException(validationResult.getErrorMessage());
        }

        // 3. 应用策略限制
        int effectiveLimit = Math.min(request.getLimit(), queryPolicy.getMaxRows());

        // 4. 执行查询（Infrastructure 层）
        QueryResult result = queryRepository.executeQuery(
                request.getSql(),
                request.getParams(),
                effectiveLimit
        );

        // 5. 敏感字段脱敏
        List<Map<String, Object>> maskedRows = maskSensitiveFields(
                result.getColumns(),
                result.getRows()
        );

        // 6. 组装响应
        return QueryResponse.builder()
                .columns(result.getColumns())
                .rows(maskedRows)
                .rowCount(result.getRowCount())
                .executionTimeMs(result.getExecutionTimeMs())
                .build();
    }

    private void validateRequest(QueryRequest request) {
        if (request.getSql() == null || request.getSql().isBlank()) {
            throw new IllegalArgumentException("SQL cannot be null or empty");
        }
        if (request.getLimit() != null && request.getLimit() <= 0) {
            throw new IllegalArgumentException("Limit must be positive");
        }
        if (request.getLimit() != null && request.getLimit() > queryPolicy.getMaxRows()) {
            throw new IllegalArgumentException("Limit exceeds maximum allowed rows: " + queryPolicy.getMaxRows());
        }
    }

    private List<Map<String, Object>> maskSensitiveFields(List<String> columns, List<QueryResult.Row> rows) {
        if (!queryPolicy.isEnableSensitiveMasking()) {
            return rows.stream()
                    .map(row -> rowToMap(columns, row))
                    .toList();
        }

        return rows.stream()
                .map(row -> {
                    Map<String, Object> map = rowToMap(columns, row);
                    map.keySet().forEach(key -> {
                        if (sensitiveFieldMasker.isSensitiveField(key)) {
                            map.put(key, sensitiveFieldMasker.mask(map.get(key)));
                        }
                    });
                    return map;
                })
                .toList();
    }

    private Map<String, Object> rowToMap(List<String> columns, QueryResult.Row row) {
        Map<String, Object> map = new LinkedHashMap<>();
        List<Object> values = row.getValues();
        for (int i = 0; i < columns.size() && i < values.size(); i++) {
            map.put(columns.get(i), values.get(i));
        }
        return map;
    }
}
