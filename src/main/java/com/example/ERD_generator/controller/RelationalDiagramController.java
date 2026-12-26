package com.example.ERD_generator.controller;

import com.example.ERD_generator.controller.diagram.dto.DiagramViewportPatchRequest;
import com.example.ERD_generator.controller.diagram.dto.NodePositionUpdateRequest;
import com.example.ERD_generator.diagram.application.port.in.RelationalDiagramUseCase;
import com.example.ERD_generator.diagram.application.port.in.result.DiagramViewportChanged;
import com.example.ERD_generator.diagram.application.port.in.result.NodeMoved;
import com.example.ERD_generator.diagram.application.port.in.result.RelationalNodeStyleChanged;
import com.example.ERD_generator.diagram.domain.common.change.NodePositionChange;
import com.example.ERD_generator.diagram.domain.common.node.DiagramNodeId;
import com.example.ERD_generator.diagram.domain.common.view.DiagramNodeStyleView;
import com.example.ERD_generator.diagram.domain.relational.change.RelationalNodeStyleChange;
import com.example.ERD_generator.diagram.domain.relational.view.RelationalDiagramView;
import com.example.ERD_generator.log.LogBodyOnFailure;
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
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/workspaces/{workspaceId}/diagrams/relational")
@RequiredArgsConstructor
@Tag(name = "Workspace Relational Diagrams", description = "Relational diagram generation and persisted diagram state APIs.")
@SecurityRequirement(name = "auth-token-cookie")
public class RelationalDiagramController {

    private final RelationalDiagramUseCase relationalDiagramUseCase;

    @PostMapping
    @Transactional
    @Operation(
            summary = "Generate relational diagram",
            description = "Maps the workspace ER model to a relational model and returns the generated relational diagram."
    )
    public ResponseEntity<RelationalDiagramView> generateDiagram(
            @AuthenticationPrincipal UserDetails userDetails,
            @Parameter(description = "Workspace id", required = true) @PathVariable Long workspaceId
    ) {
        return ResponseEntity.ok(
                relationalDiagramUseCase.generateDiagram(
                        userDetails.getId(),
                        workspaceId
                )
        );
    }

    @LogBodyOnFailure
    @PatchMapping("/nodes/{nodeId}/position")
    @Transactional
    @Operation(
            summary = "Move relational diagram node",
            description = "Persists only one relational diagram node position after a drag operation is completed."
    )
    public ResponseEntity<NodeMoved> moveNode(
            @AuthenticationPrincipal UserDetails userDetails,
            @Parameter(description = "Workspace id", required = true) @PathVariable Long workspaceId,
            @Parameter(description = "Diagram node id", required = true) @PathVariable String nodeId,
            @RequestBody NodePositionUpdateRequest request
    ) {
        return ResponseEntity.ok(
                relationalDiagramUseCase.moveNode(
                        userDetails.getId(),
                        workspaceId,
                        new NodePositionChange(
                                DiagramNodeId.of(nodeId),
                                request.toPosition()
                        )
                )
        );
    }

    @LogBodyOnFailure
    @PatchMapping("/nodes/{nodeId}/style")
    @Transactional
    @Operation(
            summary = "Change relational diagram node style",
            description = "Persists only one relational diagram node style."
    )
    public ResponseEntity<RelationalNodeStyleChanged> changeNodeStyle(
            @AuthenticationPrincipal UserDetails userDetails,
            @Parameter(description = "Workspace id", required = true) @PathVariable Long workspaceId,
            @Parameter(description = "Diagram node id", required = true) @PathVariable String nodeId,
            @RequestBody DiagramNodeStyleView request
    ) {
        return ResponseEntity.ok(
                relationalDiagramUseCase.changeNodeStyle(
                        userDetails.getId(),
                        workspaceId,
                        new RelationalNodeStyleChange(
                                DiagramNodeId.of(nodeId),
                                request
                        )
                )
        );
    }

    @LogBodyOnFailure
    @PatchMapping("/canvas/viewport")
    @Transactional
    @Operation(
            summary = "Patch relational diagram canvas viewport",
            description = "Persists only changed relational diagram pan and zoom viewport values after the viewport interaction is completed."
    )
    public ResponseEntity<DiagramViewportChanged> changeRelationalCanvasViewport(
            @AuthenticationPrincipal UserDetails userDetails,
            @Parameter(description = "Workspace id", required = true) @PathVariable Long workspaceId,
            @RequestBody DiagramViewportPatchRequest request
    ) {
        return ResponseEntity.ok(
                relationalDiagramUseCase.changeViewport(
                        userDetails.getId(),
                        workspaceId,
                        request.toChange()
                )
        );
    }
}
