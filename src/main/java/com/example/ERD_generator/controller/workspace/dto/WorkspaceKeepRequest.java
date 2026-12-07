package com.example.ERD_generator.controller.workspace.dto;

/**
 * 실습을 마친 작업 공간을 남길 때 받는 요청 본문이다.
 *
 * @param name 남길 이름. 비어 있으면 서비스가 거부한다
 */
public record WorkspaceKeepRequest(
        String name
) {
}
