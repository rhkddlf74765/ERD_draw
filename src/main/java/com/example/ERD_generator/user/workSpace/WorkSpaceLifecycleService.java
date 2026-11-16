package com.example.ERD_generator.user.workSpace;

import com.example.ERD_generator.controller.workspace.dto.WorkSpaceSummaryResponse;
import com.example.ERD_generator.controller.workspace.dto.WorkspaceCreateRequest;
import com.example.ERD_generator.controller.workspace.dto.WorkspaceCreatedResponse;
import com.example.ERD_generator.controller.workspace.dto.WorkspaceSelectedResponse;
import com.example.ERD_generator.controller.workspace.dto.WorkspaceUpdateRequest;
import com.example.ERD_generator.controller.workspace.dto.WorkspaceUpdatedResponse;
import com.example.ERD_generator.diagram.application.port.out.ErDiagramRepository;
import com.example.ERD_generator.diagram.domain.erd.ErDiagramFactory;
import com.example.ERD_generator.user.User;
import com.example.ERD_generator.user.UserRepository;
import com.example.ERD_generator.user.workSpace.workSpaceLine.WorkSpaceLineEditor;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 워크스페이스의 생성, 수정, 선택, 삭제 같은 생명주기 use case를 담당한다.
 */
@Service
@RequiredArgsConstructor
public class WorkSpaceLifecycleService {

    private final UserRepository userRepository;
    private final WorkSpaceRepository workSpaceRepository;
    private final WorkSpaceLineEditor workSpaceLineEditor;
    private final ErDiagramFactory erDiagramFactory;
    private final ErDiagramRepository erDiagramRepository;

    /**
     * 사용자가 소유한 워크스페이스 요약 목록을 조회한다.
     *
     * @param userId 인증된 사용자 id
     * @return 최근 수정 시각 기준으로 정렬된 워크스페이스 요약 목록
     */
    @Transactional(readOnly = true)
    public List<WorkSpaceSummaryResponse> listWorkspacesSummaries(Long userId) {
        return workSpaceRepository.findWorkspaceSummariesByOwnerIdOrderByUpdatedAtDesc(userId);
    }

    /**
     * 새 워크스페이스를 만들고 편집을 시작할 수 있도록 최초 빈 라인을 생성한다.
     *
     * @param userId 인증된 사용자 id
     * @param request 워크스페이스 이름과 SQL 방언
     * @return 생성된 워크스페이스 응답
     */
    @Transactional
    public WorkspaceCreatedResponse createWorkspace(Long userId, WorkspaceCreateRequest request) {
        User user = getRequiredUser(userId);

        WorkSpace workSpace = WorkSpace.create(request);

        user.addWorkSpace(workSpace);
        workSpaceRepository.save(workSpace);
        workSpaceLineEditor.initializeLines(workSpace.getId());
        erDiagramRepository.save(erDiagramFactory.create(workSpace.getId()));
        return WorkspaceCreatedResponse.from(workSpace);
    }

    /**
     * 워크스페이스 이름과 {@link SqlDialectType}을 변경한다.
     *
     * @param userId 인증된 사용자 id
     * @param workspaceId 수정할 워크스페이스 id
     * @param request 변경할 메타데이터
     * @return 수정된 워크스페이스 응답
     */
    @Transactional
    public WorkspaceUpdatedResponse updateWorkspaceMeta(Long userId, Long workspaceId, WorkspaceUpdateRequest request) {
        WorkSpace workSpace = getRequiredWorkspace(workspaceId, userId);

        workSpace.update(request);

        return WorkspaceUpdatedResponse.from(workSpace);
    }

    /**
     * 사용자의 현재 선택 워크스페이스를 변경한다.
     *
     * @param userId 인증된 사용자 id
     * @param workspaceId 선택할 워크스페이스 id
     * @return 선택된 워크스페이스의 기본 응답
     */
    @Transactional
    public WorkspaceSelectedResponse selectWorkspace(Long userId, Long workspaceId) {
        User user = getRequiredUser(userId);
        WorkSpace workSpace = workSpaceRepository.findSelectionViewByIdAndOwnerId(workspaceId, userId)
                .orElseThrow(() -> new IllegalArgumentException("workspace not found"));

        user.selectWorkSpace(workSpace);
        userRepository.save(user);
        return WorkspaceSelectedResponse.from(workSpace);
    }

    /**
     * 사용자가 소유한 워크스페이스를 삭제한다.
     *
     * @param userId 인증된 사용자 id
     * @param workspaceId 삭제할 워크스페이스 id
     */
    @Transactional
    public void deleteWorkspace(Long userId, Long workspaceId) {
        User user = getRequiredUser(userId);
        WorkSpace workSpace = getRequiredWorkspace(workspaceId, userId);

        user.removeWorkSpace(workSpace);
        userRepository.save(user);
    }

    private User getRequiredUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("user not found"));
    }

    public WorkSpace getRequiredWorkspace(Long workspaceId, Long userId) {
        return workSpaceRepository.findByIdAndOwnerId(workspaceId, userId)
                .orElseThrow(() -> new IllegalArgumentException("workspace not found"));
    }
}
