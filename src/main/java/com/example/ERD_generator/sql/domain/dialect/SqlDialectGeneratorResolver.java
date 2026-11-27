package com.example.ERD_generator.sql.domain.dialect;

import com.example.ERD_generator.exception.UnsupportedSqlDialectException;
import java.util.*;

public final class SqlDialectGeneratorResolver {

    private final Map<SqlDialect, SqlDialectGenerator> generators;

    public SqlDialectGeneratorResolver(List<SqlDialectGenerator> generators) {
        Objects.requireNonNull(generators);

        this.generators = new EnumMap<>(SqlDialect.class);

        for (SqlDialectGenerator generator : generators) {

            this.generators.put(
                    generator.dialect(),
                    generator
            );
        }
    }

    /**
     * 생성기가 등록된 방언, 즉 실제로 SQL을 만들 수 있는 방언 목록을 돌려준다.
     * 화면의 선택지와 작업 공간 방언 검증이 모두 이 목록을 기준으로 삼는다.
     *
     * @return 지원하는 방언. enum 선언 순서를 따른다
     */
    public List<SqlDialect> supportedDialects() {
        return List.copyOf(generators.keySet());
    }

    /**
     * 이 방언으로 SQL을 만들 수 있는지 확인한다.
     *
     * @param dialect 확인할 방언
     * @return 생성기가 등록되어 있으면 true
     */
    public boolean supports(SqlDialect dialect) {
        return generators.containsKey(dialect);
    }

    /**
     * 방언에 맞는 SQL 생성기를 돌려준다.
     *
     * @param dialect 방언
     * @return 생성기
     * @throws UnsupportedSqlDialectException 생성기가 구현되지 않은 방언인 경우(예: 지원 전에 저장된 MYSQL 작업 공간)
     */
    public SqlDialectGenerator resolve(SqlDialect dialect) {
        SqlDialectGenerator generator = generators.get(dialect);

        if (generator == null) {
            throw new UnsupportedSqlDialectException(dialect);
        }

        return generator;
    }

}
