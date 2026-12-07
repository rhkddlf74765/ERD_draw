package com.example.ERD_generator.exception;

import com.example.ERD_generator.sql.domain.dialect.SqlDialect;
import lombok.Getter;

/**
 * SQL 생성기가 구현되지 않은 방언을 쓰려고 할 때 던진다.
 * 작업 공간을 그 방언으로 만들거나 바꿀 때, 그리고 저장된 방언으로 SQL을 만들 때 같은 예외를 쓴다.
 * 400(D001)으로 응답하고, 메시지에는 어떤 방언인지 담는다.
 */
@Getter
public class UnsupportedSqlDialectException extends BusinessException {

    private final SqlDialect dialect;

    /**
     * 구현되지 않은 방언으로 예외를 만든다.
     *
     * @param dialect 요청한 방언
     */
    public UnsupportedSqlDialectException(SqlDialect dialect) {
        super("Unsupported SQL dialect: " + dialect, ErrorCode.UNSUPPORTED_SQL_DIALECT);
        this.dialect = dialect;
    }
}
