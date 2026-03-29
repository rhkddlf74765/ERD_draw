package com.example.ERD_generator.parser;

import com.example.ERD_generator.applicationLayer.LineMappingDAO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@JdbcTest
@Import(LineMappingDAO.class)
public class LineMappingDAOTest {

    @Autowired
    private LineMappingDAO lineMappingDAO;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setup() {
        // 1. 기존 테이블 삭제 (테스트 격리)
        jdbcTemplate.execute("DROP TABLE IF EXISTS query_line_mapping");

        // 2. PostgreSQL 표준 문법으로 생성
        jdbcTemplate.execute("CREATE TABLE query_line_mapping (" +
                "id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, " +
                "user_id BIGINT NOT NULL, " +
                "line_number INT NOT NULL, " +
                "element_id BIGINT NOT NULL, " +
                "CONSTRAINT uk_user_line UNIQUE (user_id, line_number)" +
                ")");
    }

    @Test
    @DisplayName("중간에 라인을 삽입할 때 기존 라인 번호들이 정상적으로 뒤로 밀려야 한다")
    void incrementLineNumbersTest() {
        // given: 1, 2, 3번 라인 데이터 존재
        Long userId = 1L;
        lineMappingDAO.insert(userId, 1, 101L);
        lineMappingDAO.insert(userId, 2, 102L);
        lineMappingDAO.insert(userId, 3, 103L);

        // when: 2번 라인부터 번호를 하나씩 민다 (새로운 2번을 넣기 위해)
        lineMappingDAO.incrementLineNumbers(userId, 2);

        // then: 기존 2->3, 3->4가 되어야 함
        assertEquals(101L, lineMappingDAO.resolve(userId, 1).get());
        assertTrue(lineMappingDAO.resolve(userId, 2).isEmpty()); // 2번은 비어있음
        assertEquals(102L, lineMappingDAO.resolve(userId, 3).get());
        assertEquals(103L, lineMappingDAO.resolve(userId, 4).get());
    }

    @Test
    @DisplayName("존재하지 않는 라인 조회 시 Optional.empty를 반환한다")
    void resolveEmptyTest() {
        Optional<Long> result = lineMappingDAO.resolve(1L, 999);
        assertTrue(result.isEmpty());
    }
}
