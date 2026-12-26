package com.example.ERD_generator.controller;

import com.example.ERD_generator.controller.diagram.dto.NodePositionUpdateRequest;
import com.example.ERD_generator.diagram.application.port.in.ErDiagramUseCase;
import com.example.ERD_generator.diagram.application.port.in.result.NodeMoved;
import com.example.ERD_generator.diagram.domain.common.change.NodePositionChange;
import com.example.ERD_generator.diagram.domain.common.node.DiagramNodeId;
import com.example.ERD_generator.diagram.domain.common.view.DiagramView;
import com.example.ERD_generator.diagram.domain.common.view.DiagramViewportView;
import com.example.ERD_generator.log.LogBodyOnFailure;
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
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 워크스페이스에 저장된 다이어그램 화면 상태를 저장하는 REST 컨트롤러이다.
 */
@RestController
@RequestMapping("/api/workspaces/{workspaceId}/diagrams/erd")
@RequiredArgsConstructor
@Tag(name = "Workspace ER Diagrams", description = "Persisted diagram state APIs.")
@SecurityRequirement(name = "auth-token-cookie")
public class ErDiagramController {

    private final WorkSpaceLifecycleService workSpaceLifecycleService;
    private final ErDiagramUseCase erDiagramUseCase;

    @PutMapping
    @Transactional
    @Operation(summary = "Save diagram state", description = "Persists ERD or relational diagram node and edge state for a workspace.")
    public ResponseEntity<DiagramView> saveDiagram(
            @AuthenticationPrincipal UserDetails userDetails,
            @Parameter(description = "Workspace id", required = true) @PathVariable Long workspaceId,
            @RequestBody DiagramView request
    ) {
        workSpaceLifecycleService.getRequiredWorkspace(
                workspaceId,
                userDetails.getId()
        );

        return ResponseEntity.ok(erDiagramUseCase.saveDiagram(
                workspaceId,
                request
        ));
    }

    @LogBodyOnFailure
    @PatchMapping("/nodes/{nodeId}/position")
    @Transactional
    @Operation(
            summary = "Move ER diagram node",
            description = "Persists only one ER diagram node position after a drag operation is completed."
    )
    public ResponseEntity<NodeMoved> moveNode(
            @AuthenticationPrincipal UserDetails userDetails,
            @Parameter(description = "Workspace id", required = true) @PathVariable Long workspaceId,
            @Parameter(description = "Diagram node id", required = true) @PathVariable String nodeId,
            @RequestBody NodePositionUpdateRequest request
    ) {
        workSpaceLifecycleService.getRequiredWorkspace(
                workspaceId,
                userDetails.getId()
        );

        return ResponseEntity.ok(
                erDiagramUseCase.moveNode(
                        workspaceId,
                        new NodePositionChange(
                                DiagramNodeId.of(nodeId),
                                request.toPosition()
                        )
                )
        );
    }

    @LogBodyOnFailure
    @PatchMapping("/canvas/viewport")
    @Transactional
    @Operation(
            summary = "Save ER diagram canvas viewport",
            description = "Persists only the ER diagram pan and zoom viewport after the viewport interaction is completed."
    )
    public ResponseEntity<DiagramViewportView> saveErdCanvasViewport(
            @AuthenticationPrincipal UserDetails userDetails,
            @Parameter(description = "Workspace id", required = true) @PathVariable Long workspaceId,
            @RequestBody DiagramViewportView request
    ) {
        workSpaceLifecycleService.getRequiredWorkspace(
                workspaceId,
                userDetails.getId()
        );

        return ResponseEntity.ok(
                erDiagramUseCase.updateViewport(
                        workspaceId,
                        request
                )
        );
    }
}
