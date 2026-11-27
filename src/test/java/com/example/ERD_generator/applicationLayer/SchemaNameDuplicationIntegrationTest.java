package com.example.ERD_generator.applicationLayer;

import com.example.ERD_generator.controller.workspace.dto.WorkSpaceUpsertRequest;
import com.example.ERD_generator.exception.BusinessException;
import com.example.ERD_generator.exception.ErrorCode;
import com.example.ERD_generator.security.SecurityUtil;
import com.example.ERD_generator.support.AbstractIntegrationTest;
import com.example.ERD_generator.user.Role;
import com.example.ERD_generator.user.User;
import com.example.ERD_generator.user.UserRepository;
import com.example.ERD_generator.user.workSpace.WorkSpace;
import com.example.ERD_generator.user.workSpace.WorkSpaceRepository;
import com.example.ERD_generator.user.workSpace.workSpaceLine.WorkSpaceLineEditor;
import com.example.ERD_generator.user.workSpace.workSpaceLine.dto.request.UpsertLineRequest;
import jakarta.transaction.Transactional;
import java.text.ParseException;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 엔티티와 관계의 이름 중복 검사를 실제 줄 입력 흐름으로 검증한다.
 * 엔티티와 관계는 관계형 모델에서 둘 다 테이블 이름이 될 수 있어 이름을 함께 검사한다.
 */
@Transactional
@DisplayName("엔티티와 관계의 이름 중복")
class SchemaNameDuplicationIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private SchemaCommandOrchestrator orchestrator;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private WorkSpaceRepository workSpaceRepository;

    @Autowired
    private WorkSpaceLineEditor workSpaceLineEditor;

    private MockedStatic<SecurityUtil> mockedSecurityUtil;
    private Long workspaceId;

    /**
     * 빈 작업 공간을 만들고, 현재 사용자와 작업 공간을 그 작업 공간으로 고정한다.
     */
    @BeforeEach
    void setUp() {
        User user = User.builder()
                .email("name-dup-" + UUID.randomUUID() + "@example.com")
                .password("password")
                .name("name-dup")
                .role(Role.USER)
                .build();
        WorkSpace workspace = WorkSpace.create(new WorkSpaceUpsertRequest("name-dup", null, List.of()));
        user.addWorkSpace(workspace);
        user.selectWorkSpace(workspace);
        userRepository.saveAndFlush(user);
        workSpaceLineEditor.initializeLines(workspace.getId());

        WorkSpace saved = workSpaceRepository.findById(workspace.getId()).orElseThrow();
        workspaceId = saved.getId();
        Long userId = saved.getOwner().getId();

        mockedSecurityUtil = Mockito.mockStatic(SecurityUtil.class);
        mockedSecurityUtil.when(SecurityUtil::getCurrentUserId).thenReturn(userId);
        mockedSecurityUtil.when(SecurityUtil::getCurrentWorkspaceId).thenReturn(workspaceId);
    }

    /**
     * 정적 mock을 해제한다.
     */
    @AfterEach
    void tearDown() {
        mockedSecurityUtil.close();
    }

    /**
     * 줄 번호 1부터 차례로 입력한다.
     *
     * @param lines 입력할 DSL 줄
     * @throws ParseException 파싱 실패 시
     */
    private void input(String... lines) throws ParseException {
        for (int i = 0; i < lines.length; i++) {
            orchestrator.upsertLine(workspaceId, new UpsertLineRequest(i + 1, lines[i]));
        }
    }

    @Test
    @DisplayName("엔티티와 같은 이름의 관계는 만들 수 없다")
    void relationshipCannotReuseEntityName() throws ParseException {
        // given
        input("Entity A", "a INT PK", "Entity B", "b INT PK");

        // when & then
        assertThatThrownBy(() -> orchestrator.upsertLine(workspaceId,
                new UpsertLineRequest(5, "Relation A [A ONE TOTAL] -- [B MANY PARTIAL]")))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> org.assertj.core.api.Assertions.assertThat(e.getErrorCode())
                                .isEqualTo(ErrorCode.DUPLICATE_RELATIONSHIPTYPE_NAME));
    }

    @Test
    @DisplayName("관계와 같은 이름의 엔티티는 만들 수 없다")
    void entityCannotReuseRelationshipName() throws ParseException {
        // given
        input("Entity A", "a INT PK", "Entity B", "b INT PK", "Relation R [A ONE TOTAL] -- [B MANY PARTIAL]");

        // when & then
        assertThatThrownBy(() -> orchestrator.upsertLine(workspaceId, new UpsertLineRequest(6, "Entity R")))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> org.assertj.core.api.Assertions.assertThat(e.getErrorCode())
                                .isEqualTo(ErrorCode.DUPLICATE_ENTITYTYPE_NAME));
    }

    @Test
    @DisplayName("엔티티 줄을 같은 이름의 관계 줄로 고쳐도 자기 자신과 충돌하지 않는다")
    void replacingLineWithSameNameDoesNotConflictWithItself() throws ParseException {
        // given
        input("Entity A", "a INT PK", "Entity B", "b INT PK", "Entity X");

        // when & then
        assertThatCode(() -> orchestrator.upsertLine(workspaceId,
                new UpsertLineRequest(5, "Relation X [A ONE TOTAL] -- [B MANY PARTIAL]")))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("엔티티 이름을 다른 관계의 이름으로 바꿀 수 없다")
    void entityRenameCannotReuseRelationshipName() throws ParseException {
        // given
        input("Entity A", "a INT PK", "Entity B", "b INT PK", "Relation R [A ONE TOTAL] -- [B MANY PARTIAL]");

        // when & then
        assertThatThrownBy(() -> orchestrator.upsertLine(workspaceId, new UpsertLineRequest(3, "Entity R")))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> org.assertj.core.api.Assertions.assertThat(e.getErrorCode())
                                .isEqualTo(ErrorCode.DUPLICATE_ENTITYTYPE_NAME));
    }

    @Test
    @DisplayName("관계 이름을 다른 엔티티의 이름으로 바꿀 수 없다")
    void relationshipRenameCannotReuseEntityName() throws ParseException {
        // given
        input("Entity A", "a INT PK", "Entity B", "b INT PK", "Relation R [A ONE TOTAL] -- [B MANY PARTIAL]");

        // when & then
        assertThatThrownBy(() -> orchestrator.upsertLine(workspaceId,
                new UpsertLineRequest(5, "Relation A [A ONE TOTAL] -- [B MANY PARTIAL]")))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> org.assertj.core.api.Assertions.assertThat(e.getErrorCode())
                                .isEqualTo(ErrorCode.DUPLICATE_RELATIONSHIPTYPE_NAME));
    }

    @Test
    @DisplayName("이름을 그대로 두고 관계 줄을 고치면 자기 자신과 충돌하지 않는다")
    void editingWithoutRenameDoesNotConflictWithItself() throws ParseException {
        // given
        input("Entity A", "a INT PK", "Entity B", "b INT PK", "Relation R [A ONE TOTAL] -- [B MANY PARTIAL]");

        // when & then
        assertThatCode(() -> orchestrator.upsertLine(workspaceId,
                new UpsertLineRequest(5, "Relation R [A MANY TOTAL] -- [B MANY PARTIAL]")))
                .doesNotThrowAnyException();
    }
}
