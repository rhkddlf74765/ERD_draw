package com.example.ERD_generator.user.workSpace;

import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlDialectType;
import com.example.ERD_generator.controller.workspace.dto.DiagramResponse;
import com.example.ERD_generator.controller.workspace.dto.DiagramSaveRequest;
import com.example.ERD_generator.controller.workspace.dto.WorkSpaceResponse;
import com.example.ERD_generator.controller.workspace.dto.WorkSpaceSummaryResponse;
import com.example.ERD_generator.controller.workspace.dto.WorkSpaceUpsertRequest;
import com.example.ERD_generator.user.User;
import com.example.ERD_generator.user.UserRepository;
import com.example.ERD_generator.user.workSpace.workSpaceLine.WorkSpaceLineEditor;
import com.example.ERD_generator.user.workSpace.workSpaceLine.WorkSpaceLineFinder;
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
    private final WorkSpaceLineFinder workSpaceLineFinder;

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
    public WorkSpaceResponse createWorkspace(Long userId, WorkSpaceUpsertRequest request) {
        User user = getRequiredUser(userId);

        WorkSpace workSpace = WorkSpace.create(request);

        user.addWorkSpace(workSpace);
        workSpaceRepository.save(workSpace);
        workSpaceLineEditor.initializeLines(workSpace.getId());
        return WorkSpaceResponse.full(workSpace, workSpaceLineFinder.findAllOrdered(workSpace.getId()));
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
    public WorkSpaceResponse updateWorkspaceMeta(Long userId, Long workspaceId, WorkSpaceUpsertRequest request) {
        WorkSpace workSpace = getRequiredWorkspace(workspaceId, userId);

        workSpace.update(request);

        return WorkSpaceResponse.full(workSpace, workSpaceLineFinder.findAllOrdered(workSpace.getId()));
    }

    /**
     * 사용자의 현재 선택 워크스페이스를 변경한다.
     *
     * @param userId 인증된 사용자 id
     * @param workspaceId 선택할 워크스페이스 id
     * @return 선택된 워크스페이스의 기본 응답
     */
    @Transactional
    public WorkSpaceResponse selectWorkspace(Long userId, Long workspaceId) {
        User user = getRequiredUser(userId);
        WorkSpace workSpace = workSpaceRepository.findSelectionViewByIdAndOwnerId(workspaceId, userId)
                .orElseThrow(() -> new IllegalArgumentException("workspace not found"));

        user.selectWorkSpace(workSpace);
        userRepository.save(user);
        return WorkSpaceResponse.full(workSpace, workSpaceLineFinder.findAllOrdered(workSpace.getId()));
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

    /**
     * 워크스페이스 다이어그램 저장 요청을 검증한다.
     * <p>
     * 현재 구현에서는 ERD와 관계형 다이어그램 저장 책임이 전용 서비스로 분리되어 있으므로
     * 이 메서드는 워크스페이스 소유권만 확인한 뒤 예외를 던진다.
     *
     * @param userId 인증된 사용자 id
     * @param workspaceId 저장 대상 워크스페이스 id
     * @param request 저장할 다이어그램 상태
     * @return 현재는 반환하지 않음
     */
    @Transactional
    public DiagramResponse saveDiagram(Long userId, Long workspaceId, DiagramSaveRequest request) {
        getRequiredWorkspace(workspaceId, userId);
        throw new UnsupportedOperationException("Use dedicated diagram service for diagram commands.");
    }

    private User getRequiredUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("user not found"));
    }

    private WorkSpace getRequiredWorkspace(Long workspaceId, Long userId) {
        return workSpaceRepository.findByIdAndOwnerId(workspaceId, userId)
                .orElseThrow(() -> new IllegalArgumentException("workspace not found"));
    }
}
