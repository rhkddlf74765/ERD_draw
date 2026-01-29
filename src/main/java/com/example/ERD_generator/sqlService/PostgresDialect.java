package com.example.ERD_generator.sqlService;

import com.example.ERD_generator.common.type.AttributeType;

import java.util.Locale;
import java.util.Set;

public class PostgresDialect implements SqlDialect{

    private static final Set<String> RESERVED = Set.of(
            "user", "order", "select", "group", "where", "table", "primary", "foreign"
    );


    @Override
    public String quoteIdentifier(String identifier) {
        String norm = normalizeIdentifier(identifier);
        // Postgres는 기본적으로 소문자 folding이 있으니, 안전하게 항상 quote 하는 편이 편함
        return "\"" + norm.replace("\"", "\"\"") + "\"";
    }

    @Override
    public String mapType(AttributeType rawType) {
        if (rawType == null) return "TEXT";

        return switch (rawType) {
            case INT -> "INTEGER";
            case VARCHAR -> "VARCHAR";
            case BIGINT -> "BIGINT";
            case FLOAT -> "REAL";
            case DOUBLE -> "DOUBLE PRECISION";
            case DATE -> "DATE";
            case TIME -> "TIME";
            case DATETIME -> "TIMESTAMP";
            case TIMEZONE -> "TIMESTAMP";
            case TIMESTAMP -> "TIMESTAMP";
            case BOOLEAN -> "BOOLEAN";
            default -> throw new IllegalArgumentException("unknown rawType"); // 확장 타입은 그대로
        };
    }

    @Override
    public String formatDefaultValue(String columnType, String defaultValueLiteral) {
        if (defaultValueLiteral == null) return null;

        String v = defaultValueLiteral.trim();
        if (v.isEmpty()) return null;

        // 이미 따옴표가 있는 문자열 리터럴이면 그대로 둠: 'none'
        if (v.startsWith("'") && v.endsWith("'")) return v;

        // boolean
        String ct = columnType == null ? "" : columnType.toUpperCase(Locale.ROOT);
        if (ct.contains("BOOL")) {
            if (v.equalsIgnoreCase("true") || v.equalsIgnoreCase("false")) return v.toLowerCase(Locale.ROOT);
        }

        // 함수/키워드 (CURRENT_TIMESTAMP 등)
        if (v.equalsIgnoreCase("CURRENT_TIMESTAMP") || v.equalsIgnoreCase("NOW()")) {
            return "CURRENT_TIMESTAMP";
        }

        // 숫자면 그대로
        if (v.matches("[-+]?\\d+(\\.\\d+)?")) return v;

        // 나머지는 문자열로 간주
        return "'" + v.replace("'", "''") + "'";
    }

    @Override
    public boolean isReservedWord(String identifier) {
        if (identifier == null) return false;
        return RESERVED.contains(identifier.toLowerCase(Locale.ROOT));
    }

}
