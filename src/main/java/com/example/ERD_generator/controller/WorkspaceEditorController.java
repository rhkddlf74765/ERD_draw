package com.example.ERD_generator.controller;

import com.example.ERD_generator.applicationLayer.WorkspaceEditorLoadService;
import com.example.ERD_generator.controller.workspace.dto.WorkspaceEditorLoadResponse;
import com.example.ERD_generator.user.UserDetails;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/workspaces/{workspaceId}/editor-state")
@RequiredArgsConstructor
@Tag(name = "Workspace Editor", description = "Workspace editor state APIs.")
@SecurityRequirement(name = "auth-token-cookie")
public class WorkspaceEditorController {

    private final WorkspaceEditorLoadService workspaceEditorLoadService;

    @GetMapping
    @Operation(
            summary = "Load workspace editor state",
            description = "Returns workspace metadata, ordered lines, and the persisted ER diagram required to restore the editor."
    )
    public ResponseEntity<WorkspaceEditorLoadResponse> load(
            @AuthenticationPrincipal UserDetails userDetails,
            @Parameter(description = "Workspace id", required = true) @PathVariable Long workspaceId
    ) {
        return ResponseEntity.ok(
                workspaceEditorLoadService.load(
                        userDetails.getId(),
                        workspaceId
                )
        );
    }
}
