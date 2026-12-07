package com.example.ERD_generator.user.workSpace;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.ERD_generator.applicationLayer.SchemaCommandOrchestrator;
import com.example.ERD_generator.controller.workspace.dto.WorkspaceCreateRequest;
import com.example.ERD_generator.exception.BusinessException;
import com.example.ERD_generator.exception.ErrorCode;
import com.example.ERD_generator.security.SecurityUtil;
import com.example.ERD_generator.sql.domain.dialect.SqlDialect;
import com.example.ERD_generator.support.AbstractIntegrationTest;
import com.example.ERD_generator.user.Role;
import com.example.ERD_generator.user.User;
import com.example.ERD_generator.user.UserRepository;
import com.example.ERD_generator.user.workSpace.workSpaceLine.dto.request.UpsertLineRequest;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * 실습 시작과 남기기를 실제 DB에서 검증한다. 서비스 호출마다 커밋되도록 트랜잭션으로 감싸지 않는다.
 */
@DisplayName("실습 작업 공간 시작과 남기기 (DB 연동)")
class WorkSpacePracticeServiceIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private WorkSpaceLifecycleService lifecycleService;

    @Autowired
    private SchemaCommandOrchestrator schemaCommandOrchestrator;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long userId;

    /**
     * 테스트마다 새 사용자를 만든다. 트랜잭션을 되돌리지 않으므로 이메일이 겹치지 않게 한다.
     */
    @BeforeEach
    void setUp() {
        userId = newUser();
    }

    @Test
    @DisplayName("실습 작업 공간이 없으면 만들고 선택한다")
    void startCreatesAndSelects() {
        // when
        Long workspaceId = lifecycleService.startPractice(userId).id();

        // then
        assertThat(practiceWorkspaceIds(userId)).containsExactly(workspaceId);
        assertThat(selectedWorkspaceId(userId)).isEqualTo(workspaceId);
    }

    @Test
    @DisplayName("실습 작업 공간이 있으면 새로 만들지 않고 줄을 그대로 둔 채 선택한다")
    void startResumesExistingWithoutClearingLines() throws Exception {
        // given
        Long workspaceId = lifecycleService.startPractice(userId).id();
        writeLine(workspaceId, "Entity Student");
        lifecycleService.createWorkspace(userId, new WorkspaceCreateRequest("other", SqlDialect.POSTGRESQL));
        long linesBefore = lineCount(workspaceId);

        // when
        Long resumed = lifecycleService.startPractice(userId).id();

        // then
        assertThat(resumed).isEqualTo(workspaceId);
        assertThat(lineCount(workspaceId)).isEqualTo(linesBefore);
        assertThat(selectedWorkspaceId(userId)).isEqualTo(workspaceId);
    }

    @Test
    @DisplayName("실습 작업 공간을 남기면 이름이 바뀌고, 다음 실습 시작은 새 작업 공간을 만든다")
    void keepThenStartCreatesNewPractice() {
        // given
        Long kept = lifecycleService.startPractice(userId).id();

        // when
        lifecycleService.keepPractice(userId, kept, "Library");
        Long next = lifecycleService.startPractice(userId).id();

        // then
        assertThat(next).isNotEqualTo(kept);
        assertThat(jdbcTemplate.queryForObject(
                "select name from workspaces where id = ? and not practice", String.class, kept)).isEqualTo("Library");
        assertThat(practiceWorkspaceIds(userId)).containsExactly(next);
    }

    @Test
    @DisplayName("실습 작업 공간이 아니면 남기기는 409로 거부된다")
    void keepRejectsRegularWorkspace() {
        // given
        Long regular = lifecycleService.createWorkspace(userId, new WorkspaceCreateRequest("regular", SqlDialect.POSTGRESQL)).id();

        // when & then
        assertThatThrownBy(() -> lifecycleService.keepPractice(userId, regular, "Library"))
                .isInstanceOfSatisfying(BusinessException.class,
                        exception -> assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.NOT_PRACTICE_WORKSPACE));
    }

    @Test
    @DisplayName("다른 사용자의 실습 작업 공간은 남길 수 없다")
    void keepRejectsOtherUsersWorkspace() {
        // given
        Long othersPractice = lifecycleService.startPractice(newUser()).id();

        // when & then
        assertThatThrownBy(() -> lifecycleService.keepPractice(userId, othersPractice, "Mine"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("실습 시작을 동시에 두 번 보내도 실습 작업 공간은 하나만 생긴다")
    void concurrentStartsCreateOnePractice() throws Exception {
        // given
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch go = new CountDownLatch(1);
        Callable<Long> start = () -> {
            ready.countDown();
            go.await();
            return lifecycleService.startPractice(userId).id();
        };
        ExecutorService executor = Executors.newFixedThreadPool(2);
        List<Future<Long>> results = new ArrayList<>();

        // when
        try {
            results.add(executor.submit(start));
            results.add(executor.submit(start));
            ready.await();
            go.countDown();

            // then
            assertThat(results.get(0).get()).isEqualTo(results.get(1).get());
        } finally {
            executor.shutdownNow();
        }
        assertThat(practiceWorkspaceIds(userId)).hasSize(1);
    }

    /**
     * 이메일이 겹치지 않는 새 사용자를 저장한다.
     *
     * @return 사용자 id
     */
    private Long newUser() {
        return userRepository.save(User.builder()
                .email("practice-" + UUID.randomUUID() + "@example.com")
                .password("password")
                .name("practice-test")
                .role(Role.USER)
                .build()).getId();
    }

    /**
     * 작업 공간의 1번 줄에 내용을 쓴다. 줄 저장 서비스가 로그인 사용자를 SecurityUtil로 읽으므로 그동안만 고정한다.
     *
     * @param workspaceId 작업 공간 id
     * @param content 줄 내용
     * @throws Exception 줄이 문법에 맞지 않는 경우
     */
    private void writeLine(Long workspaceId, String content) throws Exception {
        try (MockedStatic<SecurityUtil> security = Mockito.mockStatic(SecurityUtil.class)) {
            security.when(SecurityUtil::getCurrentUserId).thenReturn(userId);
            security.when(SecurityUtil::getCurrentWorkspaceId).thenReturn(workspaceId);
            schemaCommandOrchestrator.upsertLine(workspaceId, new UpsertLineRequest(1, content));
        }
    }

    /**
     * 사용자의 실습 작업 공간 id 목록을 읽는다.
     *
     * @param ownerId 사용자 id
     * @return 실습 작업 공간 id 목록
     */
    private List<Long> practiceWorkspaceIds(Long ownerId) {
        return jdbcTemplate.queryForList("select id from workspaces where owner_id = ? and practice", Long.class, ownerId);
    }

    /**
     * 사용자가 지금 선택한 작업 공간 id를 읽는다.
     *
     * @param ownerId 사용자 id
     * @return 선택된 작업 공간 id
     */
    private Long selectedWorkspaceId(Long ownerId) {
        return jdbcTemplate.queryForObject("select selected_workspace_id from users where id = ?", Long.class, ownerId);
    }

    /**
     * 작업 공간의 줄 수를 센다.
     *
     * @param workspaceId 작업 공간 id
     * @return 줄 수
     */
    private long lineCount(Long workspaceId) {
        return jdbcTemplate.queryForObject("select count(*) from script_line where workspace_id = ?", Long.class, workspaceId);
    }
}
