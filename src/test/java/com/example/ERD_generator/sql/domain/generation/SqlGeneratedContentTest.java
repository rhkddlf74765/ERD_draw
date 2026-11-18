package com.example.ERD_generator.sql.domain.generation;

import com.example.ERD_generator.support.UnitTest;
import com.example.ERD_generator.sql.domain.dialect.SqlDialect;
import com.example.ERD_generator.sql.domain.generation.SqlGeneratedContent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@UnitTest
@DisplayName("SQL 생성 결과")
class SqlGeneratedContentTest {

    @Test
    @DisplayName("Dialect와 SQL statement들로 생성 결과를 만들 수 있다")
    void create() {
        SqlGeneratedContent content =
                new SqlGeneratedContent(
                        SqlDialect.POSTGRESQL,
                        List.of(
                                "CREATE TABLE users (...);"
                        )
                );

        assertEquals(
                SqlDialect.POSTGRESQL,
                content.sqlDialect()
        );

        assertEquals(
                List.of("CREATE TABLE users (...);"),
                content.statements()
        );
    }

    @Test
    @DisplayName("생성 결과는 사용된 SQL Dialect를 가진다")
    void containDialect() {
        SqlGeneratedContent content =
                new SqlGeneratedContent(
                        SqlDialect.MYSQL,
                        List.of()
                );

        assertEquals(
                SqlDialect.MYSQL,
                content.sqlDialect()
        );
    }

    @Test
    @DisplayName("생성 결과는 여러 SQL statement를 가질 수 있다")
    void containStatements() {
        List<String> statements =
                List.of(
                        "CREATE TABLE users (...);",
                        "CREATE TABLE workspace (...);",
                        "CREATE TABLE entity (...);"
                );

        SqlGeneratedContent content =
                new SqlGeneratedContent(
                        SqlDialect.POSTGRESQL,
                        statements
                );

        assertEquals(
                statements,
                content.statements()
        );

        assertEquals(
                3,
                content.statements().size()
        );
    }
}
