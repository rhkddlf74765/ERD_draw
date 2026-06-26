package com.example.ERD_generator.controller;

import com.example.ERD_generator.controller.workspace.dto.WorkSpaceSummaryResponse;
import com.example.ERD_generator.user.UserDetails;
import com.example.ERD_generator.user.workSpace.WorkSpaceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/workspaces")
@RequiredArgsConstructor
@Tag(name = "Workspace Queries", description = "Workspace query APIs.")
@SecurityRequirement(name = "auth-token-cookie")
public class WorkspaceQueryController {

    private final WorkSpaceService workSpaceService;

    @GetMapping
    @Transactional(readOnly = true)
    @Operation(summary = "List workspaces", description = "Returns all workspaces owned by the authenticated user.")
    public List<WorkSpaceSummaryResponse> list(@AuthenticationPrincipal UserDetails userDetails) {
        return workSpaceService.listWorkspaces(userDetails.getId());
    }
}
