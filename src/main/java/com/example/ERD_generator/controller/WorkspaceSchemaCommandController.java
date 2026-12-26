package com.example.ERD_generator.controller;

import com.example.ERD_generator.application.dto.responseDTO.LineAndDiagramCommandResponse;
import com.example.ERD_generator.applicationLayer.SchemaCommandOrchestrator;
import com.example.ERD_generator.controller.workspace.WorkspaceAccessService;
import com.example.ERD_generator.log.LogBodyOnFailure;
import com.example.ERD_generator.user.UserDetails;
import com.example.ERD_generator.user.workSpace.workSpaceLine.dto.request.DeleteLineRequest;
import com.example.ERD_generator.user.workSpace.workSpaceLine.dto.request.UpsertLineRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.text.ParseException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 워크스페이스 DSL 라인 변경을 받아 ERD 모델과 다이어그램 상태 변경을 요청하는 command 컨트롤러이다.
 */
@RestController
@RequestMapping("/api/workspaces/{workspaceId}")
@RequiredArgsConstructor
@Tag(name = "Workspace Schema Commands", description = "DSL line editing and diagram rendering APIs for a workspace.")
@SecurityRequirement(name = "auth-token-cookie")
public class WorkspaceSchemaCommandController {

    private final SchemaCommandOrchestrator schemaCommandOrchestrator;
    private final WorkspaceAccessService workspaceAccessService;

    /**
     * 사용자가 입력한 DSL 라인을 생성하거나 갱신하고 ERD 다이어그램 변경 결과를 반환한다.
     *
     * @param userDetails 인증 사용자 정보
     * @param workspaceId 변경 대상 워크스페이스 id
     * @param request 라인 생성/갱신 요청
     * @return 다이어그램 command 응답
     * @throws ParseException DSL 파싱 실패 시 발생
     */
    @LogBodyOnFailure
    @PostMapping("/lines")
    @Transactional
    @Operation(summary = "Create DSL line", description = "Parses a new DSL line, updates the ERD model, and returns the current diagram state.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Line created"),
            @ApiResponse(responseCode = "400", description = "Invalid DSL input", content = @Content(schema = @Schema(implementation = com.example.ERD_generator.exception.GlobalExceptionHandler.SimpleMessageResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required")
    })
    public ResponseEntity<LineAndDiagramCommandResponse> upsertLine(
            @AuthenticationPrincipal UserDetails userDetails,
            @Parameter(description = "Workspace id", required = true) @PathVariable Long workspaceId,
            @RequestBody UpsertLineRequest request
    ) throws ParseException {
        workspaceAccessService.ensureSelectedWorkspace(userDetails.getId(), workspaceId);
        return ResponseEntity.ok(schemaCommandOrchestrator.upsertLine(workspaceId, request));
    }

    /**
     * 사용자가 지정한 DSL 라인을 삭제하고 ERD 다이어그램 변경 결과를 반환한다.
     *
     * @param userDetails 인증 사용자 정보
     * @param workspaceId 변경 대상 워크스페이스 id
     * @param request 라인 삭제 요청
     * @return 다이어그램 command 응답
     */
    @LogBodyOnFailure
    @DeleteMapping("/lines")
    @Transactional
    @Operation(summary = "Delete DSL line", description = "Deletes a DSL line and returns the updated diagram state.")
    public ResponseEntity<LineAndDiagramCommandResponse> deleteLine(
            @AuthenticationPrincipal UserDetails userDetails,
            @Parameter(description = "Workspace id", required = true) @PathVariable Long workspaceId,
            @RequestBody DeleteLineRequest request
    ) {
        workspaceAccessService.ensureSelectedWorkspace(userDetails.getId(), workspaceId);
        return ResponseEntity.ok(schemaCommandOrchestrator.deleteLine(workspaceId, request));
    }
}
