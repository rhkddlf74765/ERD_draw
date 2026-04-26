package com.example.ERD_generator.applicationLayer;

import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import com.example.ERD_generator.security.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class LineMappingDAO {

    private final JdbcTemplate jdbcTemplate;

    /**
     * 특정 유저의 특정 라인 조회
     * @param userId
     * @param lineNumber
     * @return
     */
    public Optional<Long> resolve(Long workspaceId, int lineNumber) {

        String sql = "SELECT element_id FROM query_line_mapping WHERE workspace_id = ? AND line_number = ?";

        try {
            return Optional.ofNullable(jdbcTemplate.queryForObject(sql, Long.class, workspaceId, lineNumber));
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    /**
     * Attribute를 추가할 때 해당 속성이 포함될 수 있는 부모 스키마 객체의 Line Number를 찾는다.
     * @param userId
     * @param currentLine
     * @return
     */
    public Optional<Integer> findNearestParentLine(Long workspaceId, int currentLine) {
        // 부모가 될 수 있는 타입을 내부에서 상수로 관리하거나 직접 쿼리에 주입
        String sql = "SELECT line_number FROM query_line_mapping " +
                "WHERE workspace_id = ? " +
                "  AND line_number < ? " +
                "  AND element_type IN ('ENTITY', 'RELATIONSHIP') " + // 타입을 쿼리에 고정
                "ORDER BY line_number DESC LIMIT 1";

        try {
            return Optional.ofNullable(jdbcTemplate.queryForObject(sql, Integer.class, workspaceId, currentLine));
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    // 중간 삽입을 위한 번호 밀어내기 (+1)
    public void incrementLineNumbers(Long workspaceId, int startLineNumber) {

        String sql = "UPDATE query_line_mapping SET line_number = line_number + 1 " +
                "WHERE workspace_id = ? AND line_number >= ? ";

        jdbcTemplate.update(sql, workspaceId, startLineNumber);
    }

    // 특정 줄의 정보(elementId)를 변경하는 메서드
    public void updateElementId(Long workspaceId, int lineNumber, Long newElementId) {

        String sql = "UPDATE query_line_mapping SET element_id = ? " +
                "WHERE workspace_id = ? AND line_number = ?";

        jdbcTemplate.update(sql, newElementId, workspaceId, lineNumber);
    }

    // 삭제를 위한 번호 당기기 (-1)
    public void decrementLineNumbers(Long workspaceId, int deletedLineNumber) {

        String sql = "UPDATE query_line_mapping SET line_number = line_number - 1 " +
                "WHERE workspace_id = ? AND line_number > ?";

        jdbcTemplate.update(sql, workspaceId, deletedLineNumber);
    }

    // 현재 유저의 마지막 줄 번호를 가져오는 메서드 (자동 insert용)
    public int getLastLineNumber(Long workspaceId) {

        String sql = "SELECT COALESCE(MAX(line_number), 0) FROM query_line_mapping WHERE workspace_id = ?";
        return jdbcTemplate.queryForObject(sql, Integer.class, workspaceId);
    }

    // 매핑 추가
    public void insert(Long workspaceId, int lineNumber, Long elementId, EntryType entryType) {
        String sql = "INSERT INTO query_line_mapping (workspace_id, line_number, element_id, element_type) VALUES (?, ?, ?, ?)";
        int result = jdbcTemplate.update(sql, workspaceId, lineNumber, elementId, entryType.name());
        if (result != 1) {
            throw new RuntimeException("Insert failed");
        }
    }

    // 3. 마지막에 자동 추가하는 insert (기존 insert 활용)
    public void insertAtEnd(Long workspaceId, Long elementId, EntryType entryType) {
        int nextLine = getLastLineNumber(workspaceId) + 1;
        insert(workspaceId, nextLine, elementId, entryType);
    }

    // 유저의 전체 데이터 삭제 (초기화)
    public void clearAll(Long workspaceId) {

        String sql = "DELETE FROM query_line_mapping WHERE workspace_id = ?";
        jdbcTemplate.update(sql, workspaceId);
    }

    public void deleteByLine(Long workspaceId, int lineNumber) {
        String sql = "DELETE FROM query_line_mapping WHERE workspace_id = ? AND line_number = ?";

        // update 메서드는 영향받은 행의 수를 반환합니다.
        int rowsAffected = jdbcTemplate.update(sql, workspaceId, lineNumber);

        if (rowsAffected == 0) {
            // 삭제할 데이터가 없을 경우 예외를 던지거나 로그를 남길 수 있습니다.
            throw new IllegalArgumentException("삭제할 라인 정보를 찾을 수 없습니다. Line: " + lineNumber);
        }
    }
}
