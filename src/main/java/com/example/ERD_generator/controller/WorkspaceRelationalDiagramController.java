package com.example.ERD_generator.controller;

import com.example.ERD_generator.applicationLayer.RelationalModelCommandService;
import com.example.ERD_generator.application.dto.responseDTO.DiagramCommandResponse;
import com.example.ERD_generator.controller.workspace.WorkspaceAccessService;
import com.example.ERD_generator.user.UserDetails;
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
 * 워크스페이스의 ERD 요소를 관계형 모델 다이어그램으로 변환하는 command 컨트롤러이다.
 */
@RestController
@RequestMapping("/api/workspaces/{workspaceId}")
@RequiredArgsConstructor
@Tag(name = "Workspace Relational Diagram Commands", description = "Relational diagram rendering APIs for a workspace.")
@SecurityRequirement(name = "auth-token-cookie")
public class WorkspaceRelationalDiagramController {

    private final RelationalModelCommandService relationalModelCommandService;
    private final WorkspaceAccessService workspaceAccessService;

    /**
     * 현재 워크스페이스의 ERD 모델을 관계형 모델로 변환하고 다이어그램 응답을 반환한다.
     *
     * @param userDetails 인증 사용자 정보
     * @param workspaceId 변환 대상 워크스페이스 id
     * @return 관계형 모델 다이어그램 command 응답
     */
    @PostMapping("/draw-relational")
    @Transactional
    @Operation(summary = "Draw relational model", description = "Transforms current workspace ER elements into relational tables and returns the relational diagram state.")
    public ResponseEntity<DiagramCommandResponse> drawRelationalModel(
            @AuthenticationPrincipal UserDetails userDetails,
            @Parameter(description = "Workspace id", required = true) @PathVariable Long workspaceId
    ) {
        workspaceAccessService.ensureSelectedWorkspace(userDetails, workspaceId);
        return ResponseEntity.ok(relationalModelCommandService.drawRelationalModel(workspaceId));
    }
}
