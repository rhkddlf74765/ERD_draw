package com.example.ERD_generator.controller;

import com.example.ERD_generator.controller.workspace.dto.WorkSpaceSummaryResponse;
import com.example.ERD_generator.user.UserDetails;
import com.example.ERD_generator.user.workSpace.WorkSpaceLifecycleService;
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

/**
 * 인증된 사용자가 소유한 워크스페이스 요약 목록을 반환하는 query 전용 컨트롤러이다.
 */
@RestController
@RequestMapping("/api/workspaces")
@RequiredArgsConstructor
@Tag(name = "Workspace Summaries", description = "Workspace summary query APIs.")
@SecurityRequirement(name = "auth-token-cookie")
public class WorkspaceSummaryController {

    private final WorkSpaceLifecycleService workSpaceLifecycleService;

    /**
     * 워크스페이스 목록 화면에 필요한 요약 데이터를 조회한다.
     *
     * @param userDetails 인증 사용자 정보
     * @return 사용자의 워크스페이스 요약 목록
     */
    @GetMapping
    @Transactional(readOnly = true)
    @Operation(summary = "List workspace summaries", description = "Returns workspace summaries owned by the authenticated user.")
    public List<WorkSpaceSummaryResponse> list(@AuthenticationPrincipal UserDetails userDetails) {
        return workSpaceLifecycleService.listWorkspacesSummaries(userDetails.getId());
    }
}
