package com.example.ERD_generator.application.Transformer.rel2Sql.sqlService;

import com.example.ERD_generator.common.type.AttributeType;

public interface SqlDialect {

    /** 예: Postgres -> "User", MySQL -> `User` */
    String quoteIdentifier(String identifier);

    /** 내부 타입 문자열을 DB 타입으로 매핑 */
    String mapType(AttributeType type);

    /** DEFAULT 값 문자열을 DB 문법에 맞게 포맷 */
    String formatDefaultValue(String columnType, String defaultValueLiteral);

    /** 예약어 여부(필요하면 quote 정책에 활용) */
    boolean isReservedWord(String identifier);

    /** 식별자 정규화(원하면 snake_case 등) */
    default String normalizeIdentifier(String identifier) {
        // 지금은 “있는 그대로” 사용. 필요하면 여기서 snake_case 변환 등을 수행.

        if (identifier == null) {
            return null;
        }
        return identifier.trim();
    }

}
