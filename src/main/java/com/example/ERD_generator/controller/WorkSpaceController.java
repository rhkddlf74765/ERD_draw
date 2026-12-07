package com.example.ERD_generator.controller;

import com.example.ERD_generator.controller.workspace.dto.WorkspaceCreateRequest;
import com.example.ERD_generator.controller.workspace.dto.WorkspaceKeepRequest;
import com.example.ERD_generator.controller.workspace.dto.WorkspaceCreatedResponse;
import com.example.ERD_generator.controller.workspace.dto.WorkspaceSelectedResponse;
import com.example.ERD_generator.controller.workspace.dto.WorkspaceUpdateRequest;
import com.example.ERD_generator.controller.workspace.dto.WorkspaceUpdatedResponse;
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
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 워크스페이스 생성, 수정, 선택, 삭제를 제공하는 REST 컨트롤러이다.
 */
@RestController
@RequestMapping("/api/workspaces")
@RequiredArgsConstructor
@Tag(name = "Workspaces", description = "Workspace lifecycle APIs.")
@SecurityRequirement(name = "auth-token-cookie")
public class WorkSpaceController {

    private final WorkSpaceLifecycleService workSpaceLifecycleService;

    /**
     * 인증된 사용자의 새 워크스페이스를 생성한다.
     *
     * @param userDetails 인증 사용자 정보
     * @param request 생성할 워크스페이스 메타데이터
     * @return 생성된 워크스페이스 응답
     */
    @PostMapping
    @Transactional
    @Operation(summary = "Create workspace", description = "Creates a new workspace for the authenticated user.")
    public ResponseEntity<WorkspaceCreatedResponse> create(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestBody WorkspaceCreateRequest request
    ) {
        return ResponseEntity.ok(workSpaceLifecycleService.createWorkspace(userDetails.getId(), request));
    }

    /**
     * 인증된 사용자가 소유한 워크스페이스 메타데이터를 수정한다.
     *
     * @param userDetails 인증 사용자 정보
     * @param workspaceId 수정할 워크스페이스 id
     * @param request 변경할 워크스페이스 메타데이터
     * @return 수정된 워크스페이스 응답
     */
    @PutMapping("/{workspaceId}")
    @Transactional
    @Operation(summary = "Update workspace", description = "Updates workspace metadata such as name and SQL dialect.")
    public ResponseEntity<WorkspaceUpdatedResponse> update(
            @AuthenticationPrincipal UserDetails userDetails,
            @Parameter(description = "Workspace id", required = true) @PathVariable Long workspaceId,
            @RequestBody WorkspaceUpdateRequest request
    ) {
        return ResponseEntity.ok(workSpaceLifecycleService.updateWorkspaceMeta(userDetails.getId(), workspaceId, request));
    }

    /**
     * 인증된 사용자의 현재 선택 워크스페이스를 변경한다.
     *
     * @param userDetails 인증 사용자 정보
     * @param workspaceId 선택할 워크스페이스 id
     * @return 선택된 워크스페이스 응답
     */
    @PostMapping("/{workspaceId}/select")
    @Transactional
    @Operation(summary = "Select workspace", description = "Marks the target workspace as selected.")
    public ResponseEntity<WorkspaceSelectedResponse> select(
            @AuthenticationPrincipal UserDetails userDetails,
            @Parameter(description = "Workspace id", required = true) @PathVariable Long workspaceId
    ) {
        return ResponseEntity.ok(workSpaceLifecycleService.selectWorkspace(userDetails.getId(), workspaceId));
    }

    /**
     * 인증된 사용자의 실습 작업 공간을 선택한다. 없으면 만든다. 줄은 비우지 않아 이어서 할 수 있다.
     *
     * @param userDetails 인증 사용자 정보
     * @return 선택된 실습 작업 공간
     */
    @PostMapping("/practice")
    @Operation(summary = "Start practice", description = "Selects the practice workspace, creating it if none exists. Lines are kept so the practice can resume.")
    public ResponseEntity<WorkspaceSelectedResponse> startPractice(
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        return ResponseEntity.ok(workSpaceLifecycleService.startPractice(userDetails.getId()));
    }

    /**
     * 실습을 마친 작업 공간을 새 이름의 일반 작업 공간으로 남긴다.
     *
     * @param userDetails 인증 사용자 정보
     * @param workspaceId 남길 실습 작업 공간 id
     * @param request 남길 이름
     * @return 바뀐 작업 공간
     */
    @PostMapping("/{workspaceId}/keep")
    @Operation(summary = "Keep practice workspace", description = "Renames the practice workspace and turns it into a regular workspace.")
    public ResponseEntity<WorkspaceUpdatedResponse> keepPractice(
            @AuthenticationPrincipal UserDetails userDetails,
            @Parameter(description = "Workspace id", required = true) @PathVariable Long workspaceId,
            @RequestBody WorkspaceKeepRequest request
    ) {
        return ResponseEntity.ok(workSpaceLifecycleService.keepPractice(userDetails.getId(), workspaceId, request.name()));
    }

    /**
     * 인증된 사용자가 소유한 워크스페이스를 삭제한다.
     *
     * @param userDetails 인증 사용자 정보
     * @param workspaceId 삭제할 워크스페이스 id
     * @return 본문 없는 삭제 응답
     */
    @DeleteMapping("/{workspaceId}")
    @Transactional
    @Operation(summary = "Delete workspace", description = "Deletes a workspace owned by the authenticated user.")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal UserDetails userDetails,
            @Parameter(description = "Workspace id", required = true) @PathVariable Long workspaceId
    ) {
        workSpaceLifecycleService.deleteWorkspace(userDetails.getId(), workspaceId);
        return ResponseEntity.noContent().build();
    }
}
