package com.example.ERD_generator.controller;

import com.example.ERD_generator.controller.workspace.dto.DiagramResponse;
import com.example.ERD_generator.controller.workspace.dto.DiagramSaveRequest;
import com.example.ERD_generator.user.UserDetails;
import com.example.ERD_generator.user.workSpace.WorkSpaceLifecycleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 워크스페이스에 저장된 다이어그램 화면 상태를 저장하는 REST 컨트롤러이다.
 */
@RestController
@RequestMapping("/api/workspaces/{workspaceId}/diagrams")
@RequiredArgsConstructor
@Tag(name = "Workspace Diagrams", description = "Persisted diagram state APIs.")
@SecurityRequirement(name = "auth-token-cookie")
public class WorkspaceDiagramController {

    private final WorkSpaceLifecycleService workSpaceLifecycleService;

    /**
     * ERD 또는 관계형 다이어그램의 노드/엣지 상태 저장을 요청한다.
     * <p>
     * 현재 {@link WorkSpaceLifecycleService#saveDiagram(Long, Long, DiagramSaveRequest)}는 전용 다이어그램 서비스를 사용하도록 예외를 던진다.
     *
     * @param userDetails 인증 사용자 정보
     * @param workspaceId 저장 대상 워크스페이스 id
     * @param request 저장할 다이어그램 상태
     * @return 저장된 다이어그램 응답
     */
    @PutMapping
    @Transactional
    @Operation(summary = "Save diagram state", description = "Persists ERD or relational diagram node and edge state for a workspace.")
    public ResponseEntity<DiagramResponse> saveDiagram(
            @AuthenticationPrincipal UserDetails userDetails,
            @Parameter(description = "Workspace id", required = true) @PathVariable Long workspaceId,
            @RequestBody DiagramSaveRequest request
    ) {
        return ResponseEntity.ok(workSpaceLifecycleService.saveDiagram(userDetails.getId(), workspaceId, request));
    }
}
