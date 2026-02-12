package com.example.ERD_generator.applicationLayer;

import com.example.ERD_generator.security.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class LineMappingDAO {

    private final JdbcTemplate jdbcTemplate;

    // 특정 유저의 특정 라인 조회
    public Long resolve(Long userId, int lineNumber) {

        String sql = "SELECT element_id FROM query_line_mapping WHERE user_id = ? AND line_number = ?";

        return jdbcTemplate.queryForObject(sql, Long.class, userId, lineNumber);
    }

    // 중간 삽입을 위한 번호 밀어내기 (+1)
    public void incrementLineNumbers(Long userId, int startLineNumber) {

        String sql = "UPDATE query_line_mapping SET line_number = line_number + 1 " +
                "WHERE user_id = ? AND line_number >= ?";

        jdbcTemplate.update(sql, userId, startLineNumber);
    }

    // 특정 줄의 정보(elementId)를 변경하는 메서드
    public void updateElementId(Long userId, int lineNumber, Long newElementId) {

        String sql = "UPDATE query_line_mapping SET element_id = ? " +
                "WHERE user_id = ? AND line_number = ?";

        jdbcTemplate.update(sql, newElementId, userId, lineNumber);
    }

    // 삭제를 위한 번호 당기기 (-1)
    public void decrementLineNumbers(Long userId, int deletedLineNumber) {

        String sql = "UPDATE query_line_mapping SET line_number = line_number - 1 " +
                "WHERE user_id = ? AND line_number > ?";

        jdbcTemplate.update(sql, userId, deletedLineNumber);
    }

    // 현재 유저의 마지막 줄 번호를 가져오는 메서드 (자동 insert용)
    public int getLastLineNumber(Long userId) {

        String sql = "SELECT COALESCE(MAX(line_number), 0) FROM query_line_mapping WHERE user_id = ?";
        return jdbcTemplate.queryForObject(sql, Integer.class, userId);
    }

    // 매핑 추가
    public void insert(Long userId, int lineNumber, Long elementId) {
        String sql = "INSERT INTO query_line_mapping (user_id, line_number, element_id) VALUES (?, ?, ?)";
        jdbcTemplate.update(sql, userId, lineNumber, elementId);
    }

    // 3. 마지막에 자동 추가하는 insert (기존 insert 활용)
    public void insertAtEnd(Long userId, Long elementId) {
        int nextLine = getLastLineNumber(userId) + 1;
        insert(userId, nextLine, elementId);
    }

    // 유저의 전체 데이터 삭제 (초기화)
    public void clearAll(Long userId) {

        String sql = "DELETE FROM query_line_mapping WHERE user_id = ?";
        jdbcTemplate.update(sql, userId);
    }

    public void deleteByLine(Long userId, int lineNumber) {
        String sql = "DELETE FROM query_line_mapping WHERE user_id = ? AND line_number = ?";

        // update 메서드는 영향받은 행의 수를 반환합니다.
        int rowsAffected = jdbcTemplate.update(sql, userId, lineNumber);

        if (rowsAffected == 0) {
            // 삭제할 데이터가 없을 경우 예외를 던지거나 로그를 남길 수 있습니다.
            throw new IllegalArgumentException("삭제할 라인 정보를 찾을 수 없습니다. Line: " + lineNumber);
        }
    }
}
