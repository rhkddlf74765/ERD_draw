package com.example.ERD_generator.controller.diagram;

import com.example.ERD_generator.diagram.domain.common.view.DiagramNodeStyleView;
import com.example.ERD_generator.log.LogBodyOnFailure;
import com.example.ERD_generator.user.UserDetails;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/workspaces/{workspaceId}/diagrams/erd/styles")
@RequiredArgsConstructor
@Tag(name = "Workspace ER Diagram Styles", description = "ER diagram type style and favorite style APIs.")
@SecurityRequirement(name = "auth-token-cookie")
public class ErdDiagramStyleController {

    @LogBodyOnFailure
    @PatchMapping("/types/{nodeType}")
    @Operation(
            summary = "Change ER diagram type style",
            description = "Changes the style applied to ER diagram nodes of a specific type."
    )
    public ResponseEntity<Void> changeTypeStyle(
            @AuthenticationPrincipal UserDetails userDetails,
            @Parameter(description = "Workspace id", required = true) @PathVariable Long workspaceId,
            @Parameter(description = "ER diagram node type", required = true) @PathVariable String nodeType,
            @RequestBody DiagramNodeStyleView request
    ) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).build();
    }

    @GetMapping("/types/{nodeType}/favorites")
    @Operation(
            summary = "List ER diagram favorite styles by type",
            description = "Returns favorite styles registered for a specific ER diagram node type."
    )
    public ResponseEntity<Void> listFavoriteStyles(
            @AuthenticationPrincipal UserDetails userDetails,
            @Parameter(description = "Workspace id", required = true) @PathVariable Long workspaceId,
            @Parameter(description = "ER diagram node type", required = true) @PathVariable String nodeType
    ) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).build();
    }

    @LogBodyOnFailure
    @PostMapping("/types/{nodeType}/favorites")
    @Operation(
            summary = "Create ER diagram favorite style",
            description = "Registers a favorite style for a specific ER diagram node type."
    )
    public ResponseEntity<Void> createFavoriteStyle(
            @AuthenticationPrincipal UserDetails userDetails,
            @Parameter(description = "Workspace id", required = true) @PathVariable Long workspaceId,
            @Parameter(description = "ER diagram node type", required = true) @PathVariable String nodeType,
            @RequestBody DiagramNodeStyleView request
    ) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).build();
    }

    @DeleteMapping("/types/{nodeType}/favorites/{favoriteStyleId}")
    @Operation(
            summary = "Delete ER diagram favorite style",
            description = "Deletes a favorite style registered for a specific ER diagram node type."
    )
    public ResponseEntity<Void> deleteFavoriteStyle(
            @AuthenticationPrincipal UserDetails userDetails,
            @Parameter(description = "Workspace id", required = true) @PathVariable Long workspaceId,
            @Parameter(description = "ER diagram node type", required = true) @PathVariable String nodeType,
            @Parameter(description = "Favorite style id", required = true) @PathVariable Long favoriteStyleId
    ) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).build();
    }
}
