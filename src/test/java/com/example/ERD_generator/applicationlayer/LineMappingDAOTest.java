package com.example.ERD_generator.applicationlayer;

import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import com.example.ERD_generator.applicationLayer.LineMappingDAO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;

import java.util.Optional;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

@JdbcTest
@Import(LineMappingDAO.class)
public class LineMappingDAOTest {

    @Autowired
    private LineMappingDAO lineMappingDAO;

    private final Long TEST_USER = 100L;

    @BeforeEach
    void setup() {
        // 테스트용 테이블 생성 (PostgreSQL 문법 반영)
        // 실제 운영 환경에서는 이미 생성되어 있어야 하며, 제약 조건은 DEFERRABLE 권장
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
        Optional<Integer> parentLine = lineMappingDAO.findNearestParentLine(TEST_USER, 2, EntryType.ENTITY);

        // Then: 1번 라인이 반환되어야 함
        assertThat(parentLine).isPresent().contains(1);
    }

    @Test
    @DisplayName("번호 밀어내기(increment) 시 기존 번호들이 +1 되어야 한다")
    void incrementLineNumbersTest() {
        lineMappingDAO.insert(TEST_USER, 1, 501L, EntryType.ENTITY);
        lineMappingDAO.insert(TEST_USER, 2, 502L, EntryType.ATTRIBUTE);

        lineMappingDAO.incrementLineNumbers(TEST_USER, 1);

        assertThat(lineMappingDAO.resolve(TEST_USER, 2)).contains(501L);
        assertThat(lineMappingDAO.resolve(TEST_USER, 3)).contains(502L);
    }
}
