package com.example.ERD_generator.controller.workspace.dto;

import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlDialectType;
import java.time.LocalDateTime;

/**
 * 워크스페이스 목록 화면에 필요한 최소 메타데이터를 담는 응답 DTO이다.
 *
 * @param id 워크스페이스 id
 * @param name 워크스페이스 이름
 * @param selected 현재 선택 여부
 * @param sqlDialect SQL 방언
 * @param createdAt 생성 시각
 * @param updatedAt 수정 시각
 */
public record WorkSpaceSummaryResponse(
        Long id,
        String name,
        boolean selected,
        SqlDialectType sqlDialect,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    /**
     * SQL 방언이 null이면 기본값으로 MySQL을 사용한다.
     */
    public WorkSpaceSummaryResponse {
        if (sqlDialect == null) {
            sqlDialect = SqlDialectType.MYSQL;
        }
    }
}
