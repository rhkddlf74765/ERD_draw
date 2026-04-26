package com.example.ERD_generator.applicationlayer;

import com.example.ERD_generator.AbstractintegrationTest;
import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import com.example.ERD_generator.applicationLayer.LineMappingDAO;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Optional;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
@Import(LineMappingDAO.class)
public class LineMappingDAOTest extends AbstractintegrationTest {

    @Autowired
    private LineMappingDAO lineMappingDAO;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final Long TEST_USER = 100L;

    @BeforeEach
    void setup() {
        jdbcTemplate.execute("DROP TABLE IF EXISTS query_line_mapping");

        // 2. DAO의 SQL과 일치하는 스키마 생성 (element_type 필수 포함)
        jdbcTemplate.execute("CREATE TABLE query_line_mapping (" +
                "id SERIAL PRIMARY KEY, " +
                "workspace_id BIGINT NOT NULL, " +
                "line_number INT NOT NULL, " +
                "element_id BIGINT NOT NULL, " +
                "element_type VARCHAR(255) NOT NULL" +
                ")");
    }

    @Test
    @DisplayName("라인 매핑 저장 및 조회가 정상적으로 수행되어야 한다")
    void insertAndResolveTest() {
        lineMappingDAO.insert(TEST_USER, 1, 500L, EntryType.ENTITY);

        Optional<Long> elementId = lineMappingDAO.resolve(TEST_USER, 1);

        assertThat(elementId).isPresent().contains(500L);
    }

    @Test
    @DisplayName("역순으로 가장 가까운 부모 라인 번호를 찾아야 한다")
    void findNearestParentLineTest() {
        // Given: 1번 엔티티, 2번 속성, 3번 엔티티 순서로 저장
        lineMappingDAO.insert(TEST_USER, 1, 501L, EntryType.ENTITY);
        lineMappingDAO.insert(TEST_USER, 2, 502L, EntryType.ATTRIBUTE);
        lineMappingDAO.insert(TEST_USER, 3, 503L, EntryType.ENTITY);

        // When: 2번 라인에서 위쪽 ENTITY를 찾음
        Optional<Integer> parentLine = lineMappingDAO.findNearestParentLine(TEST_USER, 2);

        // Then: 1번 라인이 반환되어야 함
        assertThat(parentLine).isPresent().contains(1);
    }

    @Test
    @DisplayName("중간에 라인을 삽입할 때 기존 라인 번호들이 정상적으로 뒤로 밀려야 한다")
    void incrementLineNumbersTest() {
        // given: 1, 2, 3번 라인 데이터 존재
        Long userId = 1L;
        lineMappingDAO.insert(userId, 1, 101L, EntryType.ENTITY);
        lineMappingDAO.insert(userId, 2, 102L, EntryType.ENTITY);
        lineMappingDAO.insert(userId, 3, 103L, EntryType.ENTITY);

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

    @Test
    @DisplayName("라인 삭제 시 번호 당기기(decrement) 검증")
    void decrementLineNumbers() {
        lineMappingDAO.insert(1L, 1, 100L, EntryType.ENTITY);
        lineMappingDAO.insert(1L, 2, 200L, EntryType.ENTITY);

        lineMappingDAO.deleteByLine(1L, 1);
        lineMappingDAO.decrementLineNumbers(1L, 1);

        assertThat(lineMappingDAO.resolve(1L, 1)).contains(200L);
    }
}
