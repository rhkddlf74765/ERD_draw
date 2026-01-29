package com.example.ERD_generator.sqlService;

import com.example.ERD_generator.common.type.AttributeType;

import java.util.Locale;
import java.util.Set;

public class MysqlDialect implements SqlDialect{

    private static final Set<String> RESERVED = Set.of(
            "user", "order", "select", "group", "where", "table", "primary", "foreign"
    );

    @Override
    public String quoteIdentifier(String identifier) {
        String norm = normalizeIdentifier(identifier);
        return "`" + norm.replace("`", "``") + "`";
    }

    @Override
    public String mapType(AttributeType rawType) {
        if (rawType == null) return "TEXT";

        return switch (rawType) {
            case BIGINT -> "BIGINT";
            case INT -> "INT";
            case VARCHAR-> "VARCHAR(255)"; // 필요하면 길이 정책을 별도로
            case BOOLEAN -> "BOOLEAN";              // MySQL 8에서 BOOLEAN은 TINYINT(1) alias
            case TIMESTAMP -> "TIMESTAMP";
            case DATE -> "DATE";
            case TIME -> "TIME";
            case FLOAT -> "FLOAT";
            case DOUBLE -> "DOUBLE";
            case DATETIME -> "DATETIME";
            default -> throw new IllegalStateException("unknown rawType: " + rawType);
        };
    }

    @Override
    public String formatDefaultValue(String columnType, String defaultValueLiteral) {
        if (defaultValueLiteral == null) return null;

        String v = defaultValueLiteral.trim();
        if (v.isEmpty()) return null;

        if (v.startsWith("'") && v.endsWith("'")) return v;

        String ct = columnType == null ? "" : columnType.toUpperCase(Locale.ROOT);
        if (ct.contains("BOOL")) {
            if (v.equalsIgnoreCase("true") || v.equalsIgnoreCase("false")) return v.toLowerCase(Locale.ROOT);
        }

        if (v.equalsIgnoreCase("CURRENT_TIMESTAMP") || v.equalsIgnoreCase("NOW()")) {
            return "CURRENT_TIMESTAMP";
        }

        if (v.matches("[-+]?\\d+(\\.\\d+)?")) return v;

        return "'" + v.replace("'", "''") + "'";
    }

    @Override
    public boolean isReservedWord(String identifier) {
        if (identifier == null) return false;
        return RESERVED.contains(identifier.toLowerCase(Locale.ROOT));
    }
}
