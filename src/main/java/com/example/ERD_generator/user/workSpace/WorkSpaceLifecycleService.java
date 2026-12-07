package com.example.ERD_generator.user.workSpace;

import com.example.ERD_generator.controller.workspace.dto.WorkSpaceSummaryResponse;
import com.example.ERD_generator.controller.workspace.dto.WorkspaceCreateRequest;
import com.example.ERD_generator.controller.workspace.dto.WorkspaceCreatedResponse;
import com.example.ERD_generator.controller.workspace.dto.WorkspaceSelectedResponse;
import com.example.ERD_generator.controller.workspace.dto.WorkspaceUpdateRequest;
import com.example.ERD_generator.controller.workspace.dto.WorkspaceUpdatedResponse;
import com.example.ERD_generator.exception.BusinessException;
import com.example.ERD_generator.diagram.application.port.out.ErDiagramRepository;
import com.example.ERD_generator.diagram.domain.erd.ErDiagramFactory;
import com.example.ERD_generator.exception.UnsupportedSqlDialectException;
import com.example.ERD_generator.sql.domain.dialect.SqlDialect;
import com.example.ERD_generator.sql.domain.dialect.SqlDialectGeneratorResolver;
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

    /** 새로 만드는 실습 작업 공간의 이름. 실습 작업 공간은 이름이 아니라 practice 표시로 찾는다. */
    static final String PRACTICE_WORKSPACE_NAME = "Tutorial - Practice";

    private final UserRepository userRepository;
    private final WorkSpaceRepository workSpaceRepository;
    private final WorkSpaceLineEditor workSpaceLineEditor;
    private final ErDiagramFactory erDiagramFactory;
    private final ErDiagramRepository erDiagramRepository;
    private final SqlDialectGeneratorResolver sqlDialectGeneratorResolver;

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
     * @throws UnsupportedSqlDialectException 생성기가 구현되지 않은 SQL 방언을 지정한 경우
     */
    @Transactional
    public WorkspaceCreatedResponse createWorkspace(Long userId, WorkspaceCreateRequest request) {
        requireSupportedDialect(request.sqlDialect());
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
     * @throws UnsupportedSqlDialectException 생성기가 구현되지 않은 SQL 방언으로 바꾸려는 경우
     */
    @Transactional
    public WorkspaceUpdatedResponse updateWorkspaceMeta(Long userId, Long workspaceId, WorkspaceUpdateRequest request) {
        requireSupportedDialect(request.sqlDialect());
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
     * 워크스페이스 행만 지우면 딸린 줄, 스키마, 관계형 테이블, 다이어그램, 상태는 DB 외래 키(ON DELETE CASCADE, V3)가
     * 같은 트랜잭션 안에서 함께 지운다. 그래서 여기서 따로 지우지 않는다.
     *
     * @param userId 인증된 사용자 id
     * @param workspaceId 삭제할 워크스페이스 id
     * @throws IllegalArgumentException 사용자나 그 사용자의 워크스페이스가 없는 경우
     */
    @Transactional
    public void deleteWorkspace(Long userId, Long workspaceId) {
        User user = getRequiredUser(userId);
        WorkSpace workSpace = getRequiredWorkspace(workspaceId, userId);

        user.removeWorkSpace(workSpace);
        userRepository.save(user);
    }

    /**
     * 사용자의 실습 작업 공간을 선택한다. 없으면 새로 만든다.
     * 줄은 비우지 않는다. 실습은 이어서 하기 때문이다.
     * 사용자 행을 잠가, 동시에 두 번 요청해도 실습 작업 공간이 둘 생기지 않고 두 번째 요청이 첫 번째가 만든 것을 선택한다.
     *
     * @param userId 인증된 사용자 id
     * @return 선택된 실습 작업 공간
     * @throws IllegalArgumentException 사용자가 없는 경우
     */
    @Transactional
    public WorkspaceSelectedResponse startPractice(Long userId) {
        User user = userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new IllegalArgumentException("user not found"));
        WorkSpace practice = workSpaceRepository.findByOwnerIdAndPracticeTrue(userId)
                .orElseGet(() -> createPracticeWorkspace(user));

        user.selectWorkSpace(practice);
        return WorkspaceSelectedResponse.from(practice);
    }

    /**
     * 실습을 마친 작업 공간을 새 이름의 일반 작업 공간으로 남긴다. 다음 실습은 새 실습 작업 공간에서 시작한다.
     *
     * @param userId 인증된 사용자 id
     * @param workspaceId 남길 실습 작업 공간 id
     * @param name 남길 이름
     * @return 바뀐 작업 공간
     * @throws IllegalArgumentException 그 사용자의 작업 공간이 없거나 이름이 비어 있는 경우
     * @throws BusinessException 실습 작업 공간이 아닌 경우 (NOT_PRACTICE_WORKSPACE, 409)
     */
    @Transactional
    public WorkspaceUpdatedResponse keepPractice(Long userId, Long workspaceId, String name) {
        WorkSpace workSpace = getRequiredWorkspace(workspaceId, userId);

        workSpace.keepAsWorkspace(name);

        return WorkspaceUpdatedResponse.from(workSpace);
    }

    /**
     * 실습 작업 공간을 만든다. 일반 작업 공간처럼 첫 빈 줄과 ER 다이어그램을 함께 만든다.
     *
     * @param user 소유 사용자
     * @return 저장된 실습 작업 공간
     */
    private WorkSpace createPracticeWorkspace(User user) {
        WorkSpace practice = WorkSpace.createPractice(PRACTICE_WORKSPACE_NAME);
        user.addWorkSpace(practice);
        workSpaceRepository.save(practice);
        workSpaceLineEditor.initializeLines(practice.getId());
        erDiagramRepository.save(erDiagramFactory.create(practice.getId()));
        return practice;
    }

    private User getRequiredUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("user not found"));
    }

    public WorkSpace getRequiredWorkspace(Long workspaceId, Long userId) {
        return workSpaceRepository.findByIdAndOwnerId(workspaceId, userId)
                .orElseThrow(() -> new IllegalArgumentException("workspace not found"));
    }

    /**
     * 지정한 SQL 방언으로 SQL을 만들 수 있는지 확인한다. 방언을 지정하지 않았으면(null) 확인하지 않는다.
     * 화면은 지원 목록에서만 고르지만, API를 직접 호출해 구현되지 않은 방언을 저장하는 것도 막는다.
     *
     * @param dialect 요청한 방언
     * @throws UnsupportedSqlDialectException 생성기가 구현되지 않은 방언인 경우
     */
    private void requireSupportedDialect(SqlDialect dialect) {
        if (dialect != null && !sqlDialectGeneratorResolver.supports(dialect)) {
            throw new UnsupportedSqlDialectException(dialect);
        }
    }
}
