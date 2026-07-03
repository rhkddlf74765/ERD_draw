package com.example.ERD_generator.controller.workspace.dto;

import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlDialectType;
import java.util.List;

/**
 * 워크스페이스 생성 또는 수정 요청 DTO이다.
 *
 * @param name 워크스페이스 이름
 * @param sqlDialect SQL 생성 방언
 * @param lines 저장 요청에 포함될 수 있는 라인 목록, 현재 생성/수정 흐름에서는 직접 사용하지 않음
 */
public record WorkSpaceUpsertRequest(
        String name,
        SqlDialectType sqlDialect,
        List<WorkSpaceLinePayload> lines
) {
    public boolean isNameBlank() {
        return name == null || name.isBlank();
    }
}
