package com.example.ERD_generator.controller;

import com.example.ERD_generator.controller.workspace.dto.DiagramResponse;
import com.example.ERD_generator.controller.workspace.dto.DiagramSaveRequest;
import com.example.ERD_generator.controller.workspace.dto.WorkSpaceResponse;
import com.example.ERD_generator.controller.workspace.dto.WorkSpaceUpsertRequest;
import com.example.ERD_generator.diagram.DiagramData;
import com.example.ERD_generator.user.User;
import com.example.ERD_generator.user.UserDetails;
import com.example.ERD_generator.user.UserRepository;
import com.example.ERD_generator.user.WorkSpace;
import com.example.ERD_generator.user.WorkSpaceLine;
import com.example.ERD_generator.user.WorkSpaceLineService;
import com.example.ERD_generator.user.WorkSpaceRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.Comparator;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/workspaces")
@RequiredArgsConstructor
@Tag(name = "Workspaces", description = "Workspace lifecycle and persisted diagram state APIs.")
@SecurityRequirement(name = "auth-token-cookie")
public class WorkSpaceController {

    private final UserRepository userRepository;
    private final WorkSpaceRepository workSpaceRepository;
    private final WorkSpaceLineService workSpaceLineService;

    @GetMapping
    @Transactional(readOnly = true)
    @Operation(summary = "List workspaces", description = "Returns all workspaces owned by the authenticated user.")
    public List<WorkSpaceResponse> list(@AuthenticationPrincipal UserDetails userDetails) {
        return workSpaceRepository.findAllByOwnerIdOrderByUpdatedAtDesc(userDetails.getId()).stream()
                .map(this::toResponse)
                .toList();
    }

    @PostMapping
    @Transactional
    @Operation(summary = "Create workspace", description = "Creates a new workspace for the authenticated user.")
    public ResponseEntity<WorkSpaceResponse> create(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestBody WorkSpaceUpsertRequest request
    ) {
        User user = userRepository.findById(userDetails.getId())
                .orElseThrow(() -> new IllegalArgumentException("user not found"));

        WorkSpace workSpace = new WorkSpace(
                isBlank(request.name()) ? "New Workspace" : request.name().trim(),
                false
        );
        if (request.sqlDialect() != null) {
            workSpace.setSqlDialect(request.sqlDialect());
        }
        workSpace.addLine(new WorkSpaceLine(0, "", 0));

        user.addWorkSpace(workSpace);
        workSpaceRepository.save(workSpace);
        return ResponseEntity.ok(toResponse(workSpace));
    }

    @PutMapping("/{workspaceId}")
    @Transactional
    @Operation(summary = "Update workspace", description = "Updates workspace metadata and persisted editor settings.")
    public ResponseEntity<WorkSpaceResponse> update(
            @AuthenticationPrincipal UserDetails userDetails,
            @Parameter(description = "Workspace id", required = true) @PathVariable Long workspaceId,
            @RequestBody WorkSpaceUpsertRequest request
    ) {
        WorkSpace workSpace = workSpaceRepository.findByIdAndOwnerId(workspaceId, userDetails.getId())
                .orElseThrow(() -> new IllegalArgumentException("workspace not found"));

        if (!isBlank(request.name())) {
            workSpace.setName(request.name().trim());
        }

        if (request.sqlDialect() != null) {
            workSpace.setSqlDialect(request.sqlDialect());
        }

        if (request.lines() != null) {
            List<WorkSpaceLine> lines = request.lines().stream()
                    .map(line -> new WorkSpaceLine(line.lineNumber(), line.content(), line.indent()))
                    .sorted(Comparator.comparingInt(WorkSpaceLine::getLineNumber))
                    .toList();
            workSpace.replaceLines(lines);
        }

        return ResponseEntity.ok(toResponse(workSpace));
    }

    @PostMapping("/{workspaceId}/select")
    @Transactional
    @Operation(summary = "Select workspace", description = "Marks the target workspace as the currently selected workspace for the user.")
    public ResponseEntity<WorkSpaceResponse> select(
            @AuthenticationPrincipal UserDetails userDetails,
            @Parameter(description = "Workspace id", required = true) @PathVariable Long workspaceId
    ) {
        User user = userRepository.findById(userDetails.getId())
                .orElseThrow(() -> new IllegalArgumentException("user not found"));
        WorkSpace workSpace = workSpaceRepository.findByIdAndOwnerId(workspaceId, userDetails.getId())
                .orElseThrow(() -> new IllegalArgumentException("workspace not found"));

        user.selectWorkSpace(workSpace);
        userRepository.save(user);
        return ResponseEntity.ok(toResponse(workSpace));
    }

    @DeleteMapping("/{workspaceId}")
    @Transactional
    @Operation(summary = "Delete workspace", description = "Deletes a workspace owned by the authenticated user.")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal UserDetails userDetails,
            @Parameter(description = "Workspace id", required = true) @PathVariable Long workspaceId
    ) {
        User user = userRepository.findById(userDetails.getId())
                .orElseThrow(() -> new IllegalArgumentException("user not found"));
        WorkSpace workSpace = workSpaceRepository.findByIdAndOwnerId(workspaceId, userDetails.getId())
                .orElseThrow(() -> new IllegalArgumentException("workspace not found"));

        user.removeWorkSpace(workSpace);
        userRepository.save(user);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{workspaceId}/diagrams/{diagramType}")
    @Transactional
    @Operation(summary = "Save diagram state", description = "Persists ERD or relational diagram node and edge state for a workspace.")
    public ResponseEntity<DiagramResponse> saveDiagram(
            @AuthenticationPrincipal UserDetails userDetails,
            @Parameter(description = "Workspace id", required = true) @PathVariable Long workspaceId,
            @Parameter(description = "Diagram type: erd or relational", required = true, schema = @Schema(allowableValues = {"erd", "relational"})) @PathVariable String diagramType,
            @RequestBody DiagramSaveRequest request
    ) {
        WorkSpace workSpace = workSpaceRepository.findByIdAndOwnerId(workspaceId, userDetails.getId())
                .orElseThrow(() -> new IllegalArgumentException("workspace not found"));

        workSpace.initializeDiagrams();
        DiagramData diagramData = request == null ? DiagramData.empty() : new DiagramData(request.nodes(), request.edges());

        if ("erd".equalsIgnoreCase(diagramType)) {
            workSpace.getErdDiagram().setDiagramData(diagramData);
            return ResponseEntity.ok(DiagramResponse.from(workSpace.getErdDiagram()));
        }

        if ("relational".equalsIgnoreCase(diagramType)) {
            workSpace.getRelationalDiagram().setDiagramData(diagramData);
            return ResponseEntity.ok(DiagramResponse.from(workSpace.getRelationalDiagram()));
        }

        throw new IllegalArgumentException("unsupported diagram type");
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private WorkSpaceResponse toResponse(WorkSpace workSpace) {
        return WorkSpaceResponse.from(workSpace, workSpaceLineService.getSnapshots(workSpace.getId()));
    }
}
