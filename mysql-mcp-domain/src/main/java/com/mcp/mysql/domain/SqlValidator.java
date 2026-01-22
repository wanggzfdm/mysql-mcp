package com.mcp.mysql.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * SQL 安全校验器
 * Domain Layer - 无外部依赖
 */
public class SqlValidator {

    private static final List<Pattern> FORBIDDEN_PATTERNS = List.of(
            Pattern.compile("\\bINSERT\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bUPDATE\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bDELETE\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bDROP\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bALTER\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bCREATE\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bTRUNCATE\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bGRANT\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bREVOKE\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile(";"),
            Pattern.compile("--"),
            Pattern.compile("/\\*"),
            Pattern.compile("\\bSLEEP\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bBENCHMARK\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bLOAD_FILE\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bINTO\\s+OUTFILE\\b", Pattern.CASE_INSENSITIVE)
    );

    private static final List<Pattern> FORBIDDEN_DATABASES = List.of(
            Pattern.compile("\\binformation_schema\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bmysql\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bsys\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bperformance_schema\\b", Pattern.CASE_INSENSITIVE)
    );

    private static final Pattern SELECT_PATTERN = Pattern.compile("^\\s*SELECT\\b", Pattern.CASE_INSENSITIVE);

    private final AllowedTableRegistry tableRegistry;

    public SqlValidator(AllowedTableRegistry tableRegistry) {
        this.tableRegistry = tableRegistry;
    }

    public SqlValidationResult validate(String sql) {
        if (sql == null || sql.isBlank()) {
            return SqlValidationResult.invalid("SQL cannot be null or empty");
        }

        List<String> errors = new ArrayList<>();

        if (!SELECT_PATTERN.matcher(sql.trim()).find()) {
            errors.add("SQL must start with SELECT");
        }

        for (Pattern pattern : FORBIDDEN_PATTERNS) {
            if (pattern.matcher(sql).find()) {
                errors.add("SQL contains forbidden keyword or pattern: " + pattern.pattern());
                break;
            }
        }

        for (Pattern pattern : FORBIDDEN_DATABASES) {
            if (pattern.matcher(sql).find()) {
                errors.add("SQL contains forbidden database: " + pattern.pattern());
                break;
            }
        }

        if (tableRegistry.isWhitelistEnabled()) {
            List<String> extractedTables = extractTableNames(sql);
            for (String table : extractedTables) {
                if (!tableRegistry.isAllowed(table)) {
                    errors.add("Table '" + table + "' is not in the allowed whitelist");
                }
            }
        }

        return errors.isEmpty() ? SqlValidationResult.valid() : SqlValidationResult.invalid(errors);
    }

    private List<String> extractTableNames(String sql) {
        List<String> tables = new ArrayList<>();
        Pattern fromPattern = Pattern.compile("\\bFROM\\s+(\\w+)", Pattern.CASE_INSENSITIVE);
        Pattern joinPattern = Pattern.compile("\\b(?:JOIN|INNER\\s+JOIN|LEFT\\s+JOIN|RIGHT\\s+JOIN)\\s+(\\w+)", Pattern.CASE_INSENSITIVE);

        var fromMatcher = fromPattern.matcher(sql);
        while (fromMatcher.find()) {
            tables.add(fromMatcher.group(1).toLowerCase());
        }

        var joinMatcher = joinPattern.matcher(sql);
        while (joinMatcher.find()) {
            tables.add(joinMatcher.group(1).toLowerCase());
        }

        return tables;
    }
}
