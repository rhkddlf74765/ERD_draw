package com.example.ERD_generator.controller;

import com.example.ERD_generator.applicationLayer.SqlGenerationApplicationService;
import com.example.ERD_generator.controller.workspace.WorkspaceAccessService;
import com.example.ERD_generator.sql.domain.generation.SqlGeneratedContent;
import com.example.ERD_generator.user.UserDetails;
import com.example.ERD_generator.user.workSpace.WorkSpace;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 워크스페이스의 관계형 모델을 SQL 문자열로 변환하는 command 컨트롤러이다.
 */
@RestController
@RequestMapping("/api/workspaces/{workspaceId}")
@RequiredArgsConstructor
@Tag(name = "Workspace SQL Commands", description = "SQL generation APIs for a workspace.")
@SecurityRequirement(name = "auth-token-cookie")
public class WorkspaceSqlCommandController {

    private final SqlGenerationApplicationService  sqlGenerationApplicationService;
    private final WorkspaceAccessService workspaceAccessService;

    /**
     * 현재 워크스페이스의 관계형 모델 테이블을 SQL로 변환한다.
     *
     * @param userDetails 인증 사용자 정보
     * @param workspaceId SQL 생성 대상 워크스페이스 id
     * @return SQL 생성 command 응답
     */
    @PostMapping("/sql")
    @Transactional
    @Operation(summary = "Generate SQL", description = "Generates SQL from the current relational model tables in the workspace.")
    public ResponseEntity<SqlGeneratedContent> getSql(
            @AuthenticationPrincipal UserDetails userDetails,
            @Parameter(description = "Workspace id", required = true) @PathVariable Long workspaceId
    ) {
        WorkSpace workSpace = workspaceAccessService.ensureSelectedWorkspace(userDetails, workspaceId);
        return ResponseEntity.ok(sqlGenerationApplicationService.generateSql(workspaceId, workSpace.getSqlDialect()));
    }
}
