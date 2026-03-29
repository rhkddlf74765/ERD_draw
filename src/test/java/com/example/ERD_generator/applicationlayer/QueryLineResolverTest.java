package com.example.ERD_generator.applicationlayer;

import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import com.example.ERD_generator.applicationLayer.LineMappingDAO;
import com.example.ERD_generator.applicationLayer.QueryLineResolver;
import com.example.ERD_generator.security.SecurityUtil;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.Rollback;

import java.util.Optional;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

@SpringBootTest
@Transactional
@Rollback(value = false)
public class QueryLineResolverTest {

    @Autowired
    private QueryLineResolver queryLineResolver;
    @Autowired
    private LineMappingDAO lineMappingDAO;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final Long TEST_USER_ID = 100L;

    @BeforeEach
    void setup() {

        jdbcTemplate.execute("SET search_path TO test_schema");
        // 테스트용 테이블 초기화
        jdbcTemplate.execute("DROP TABLE IF EXISTS query_line_mapping");
        jdbcTemplate.execute("CREATE TABLE query_line_mapping (" +
                "id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, " +
                "user_id BIGINT NOT NULL, " +
                "line_number INT NOT NULL, " +
                "element_id BIGINT NOT NULL, " +
                "element_type VARCHAR(255) NOT NULL, " +
                // INITIALLY DEFERRED: 기본적으로 커밋 시점에 검사하도록 설정
                "CONSTRAINT uk_user_line UNIQUE (user_id, line_number) " +
                "DEFERRABLE INITIALLY DEFERRED" +
                ")");
    }

    @Test
    @DisplayName("정상적인 라인 확인 시 elementId 반환")
    void resolveSuccess() {
        try (MockedStatic<SecurityUtil> mockedSecurity = mockStatic(SecurityUtil.class)) {
            mockedSecurity.when(SecurityUtil::getCurrentUserId).thenReturn(TEST_USER_ID);

            // 1. DB에 직접 테스트 데이터 삽입
            jdbcTemplate.update("INSERT INTO query_line_mapping (user_id, line_number, element_id, element_type) VALUES (?, ?, ?, ?)",
                    TEST_USER_ID, 5, 100L, EntryType.ENTITY.name());

            // 2. 실제 서비스를 호출하여 DB 조회 로직 검증
            Long result = queryLineResolver.resolve(5);

            // 3. 검증
            assertEquals(100L, result);
        }
    }

    @Test
    @DisplayName("매핑 데이터가 없을 경우 예외 발생")
    void resolveFail() {
        try (MockedStatic<SecurityUtil> mockedSecurity = mockStatic(SecurityUtil.class)) {
            mockedSecurity.when(SecurityUtil::getCurrentUserId).thenReturn(TEST_USER_ID);

            // DB가 비어있는 상태에서 조회 시도
            assertThrows(IllegalArgumentException.class, () -> queryLineResolver.resolve(99));
        }
    }

    @Test
    @DisplayName("새로운 매핑 자동 저장(autoSave) 테스트")
    void autoSaveTest() {
        // static 메서드 모킹 (SecurityUtil)
        try (MockedStatic<SecurityUtil> mockedSecurity = mockStatic(SecurityUtil.class)) {
            mockedSecurity.when(SecurityUtil::getCurrentUserId).thenReturn(TEST_USER_ID);

            // when: 첫 번째 저장
            int firstLine = queryLineResolver.autoSave(10L, EntryType.ENTITY);
            // then
            assertEquals(1, firstLine);
            assertEquals(10L, queryLineResolver.resolve(1));

            // when: 두 번째 저장 (자동으로 다음 라인인 2번에 저장되어야 함)
            int secondLine = queryLineResolver.autoSave(20L, EntryType.ENTITY);
            // then
            assertEquals(2, secondLine);
            assertEquals(20L, queryLineResolver.resolve(2));
        }
    }

    @Test
    @DisplayName("중간 삽입(insertAt) 시 기존 라인들이 밀려나야 한다")
    void insertAtTest() {
        try (MockedStatic<SecurityUtil> mockedSecurity = mockStatic(SecurityUtil.class)) {
            mockedSecurity.when(SecurityUtil::getCurrentUserId).thenReturn(TEST_USER_ID);

            // given: 1번(ID:10), 2번(ID:20) 존재
            queryLineResolver.autoSave(10L, EntryType.ENTITY);
            queryLineResolver.autoSave(20L, EntryType.ENTITY);

            // when: 1번 자리에 새로운 ID:30 삽입
            queryLineResolver.insertAt(1, 30L, EntryType.ENTITY);

            // then: 1번은 30, 기존 1번이었던 10은 2번으로, 20은 3번으로 밀려남
            assertEquals(30L, queryLineResolver.resolve(1));
            assertEquals(10L, queryLineResolver.resolve(2));
            assertEquals(20L, queryLineResolver.resolve(3));
        }
    }

    @Test
    @DisplayName("라인 삭제(delete) 시 뒤의 라인들이 당겨져야 한다")
    void deleteTest() {
        try (MockedStatic<SecurityUtil> mockedSecurity = mockStatic(SecurityUtil.class)) {
            mockedSecurity.when(SecurityUtil::getCurrentUserId).thenReturn(TEST_USER_ID);

            // given: 1번(10), 2번(20), 3번(30) 존재
            queryLineResolver.autoSave(10L, EntryType.ENTITY);
            queryLineResolver.autoSave(20L, EntryType.ENTITY);
            queryLineResolver.autoSave(30L, EntryType.ENTITY);

            // when: 2번 삭제
            queryLineResolver.delete(2);

            // then: 1번은 유지, 3번이었던 30이 2번으로 당겨짐
            assertEquals(10L, queryLineResolver.resolve(1));
            assertEquals(30L, queryLineResolver.resolve(2));
            assertThrows(IllegalArgumentException.class, () -> queryLineResolver.resolve(3));
        }
    }

    @Test
    @DisplayName("존재하지 않는 라인 조회 시 예외가 발생한다")
    void resolveExceptionTest() {
        try (MockedStatic<SecurityUtil> mockedSecurity = mockStatic(SecurityUtil.class)) {
            mockedSecurity.when(SecurityUtil::getCurrentUserId).thenReturn(TEST_USER_ID);

            assertThrows(IllegalArgumentException.class, () -> queryLineResolver.resolve(99));
        }
    }

}
