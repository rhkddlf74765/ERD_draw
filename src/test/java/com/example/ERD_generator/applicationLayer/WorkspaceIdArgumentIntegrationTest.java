package com.example.ERD_generator.applicationLayer;

import com.example.ERD_generator.ERDEngine.repository.AttributeRepository;
import com.example.ERD_generator.ERDEngine.repository.EntityTypeRepository;
import com.example.ERD_generator.ERDEngine.repository.SchemaElementRepository;
import com.example.ERD_generator.controller.workspace.dto.WorkSpaceUpsertRequest;
import com.example.ERD_generator.security.SecurityUtil;
import com.example.ERD_generator.support.AbstractIntegrationTest;
import com.example.ERD_generator.user.Role;
import com.example.ERD_generator.user.User;
import com.example.ERD_generator.user.UserRepository;
import com.example.ERD_generator.user.workSpace.WorkSpace;
import com.example.ERD_generator.user.workSpace.workSpaceLine.WorkSpaceLineEditor;
import com.example.ERD_generator.user.workSpace.workSpaceLine.WorkSpaceLineQueryService;
import com.example.ERD_generator.user.workSpace.workSpaceLine.dto.request.DeleteLineRequest;
import com.example.ERD_generator.user.workSpace.workSpaceLine.dto.request.UpsertLineRequest;
import jakarta.transaction.Transactional;
import java.text.ParseException;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 줄을 입력한 작업 공간과 사용자가 마지막으로 선택한 작업 공간이 다를 때, 스키마 요소가 줄을 입력한 작업 공간에 저장되는지 검증한다.
 * 두 탭에서 서로 다른 작업 공간을 편집하면 이 상황이 생긴다(#47).
 */
@Transactional
@DisplayName("요청한 작업 공간에 스키마 요소 저장")
class WorkspaceIdArgumentIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private SchemaCommandOrchestrator orchestrator;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private WorkSpaceLineEditor workSpaceLineEditor;

    @Autowired
    private EntityTypeRepository entityTypeRepository;

    @Autowired
    private AttributeRepository attributeRepository;

    @Autowired
    private SchemaElementRepository schemaElementRepository;

    @Autowired
    private WorkSpaceLineQueryService lineQueryService;

    private MockedStatic<SecurityUtil> mockedSecurityUtil;
    private Long editingWorkspaceId;
    private Long selectedWorkspaceId;

    /**
     * 한 사용자에게 작업 공간 두 개를 만들고, 줄을 입력하지 않는 다른 작업 공간을 선택된 상태로 둔다.
     * 다른 탭에서 그 작업 공간을 연 상황과 같다.
     */
    @BeforeEach
    void setUp() {
        User user = User.builder()
                .email("ws-arg-" + UUID.randomUUID() + "@example.com")
                .password("password")
                .name("ws-arg")
                .role(Role.USER)
                .build();
        WorkSpace editing = WorkSpace.create(new WorkSpaceUpsertRequest("editing", null, List.of()));
        WorkSpace selected = WorkSpace.create(new WorkSpaceUpsertRequest("selected", null, List.of()));
        user.addWorkSpace(editing);
        user.addWorkSpace(selected);
        user.selectWorkSpace(selected);
        userRepository.saveAndFlush(user);
        workSpaceLineEditor.initializeLines(editing.getId());

        editingWorkspaceId = editing.getId();
        selectedWorkspaceId = selected.getId();

        mockedSecurityUtil = Mockito.mockStatic(SecurityUtil.class);
        mockedSecurityUtil.when(SecurityUtil::getCurrentUserId).thenReturn(user.getId());
        mockedSecurityUtil.when(SecurityUtil::getCurrentWorkspaceId).thenReturn(selectedWorkspaceId);
    }

    /**
     * 정적 mock을 해제한다.
     */
    @AfterEach
    void tearDown() {
        mockedSecurityUtil.close();
    }

    /**
     * 편집 중인 작업 공간에 줄 번호 1부터 차례로 입력한다.
     *
     * @param lines 입력할 DSL 줄
     * @throws ParseException 파싱 실패 시
     */
    private void input(String... lines) throws ParseException {
        for (int i = 0; i < lines.length; i++) {
            orchestrator.upsertLine(editingWorkspaceId, new UpsertLineRequest(i + 1, lines[i]));
        }
    }

    @Nested
    @DisplayName("다른 작업 공간이 선택되어 있을 때 줄을 새로 입력하면")
    class Create {

        @Test
        @DisplayName("엔티티는 줄을 입력한 작업 공간에 저장된다")
        void entityIsSavedInEditingWorkspace() throws ParseException {
            // given & when
            input("Entity Member");

            // then
            assertThat(entityTypeRepository.findByNameAndWorkspaceId("Member", editingWorkspaceId)).isPresent();
            assertThat(entityTypeRepository.findByNameAndWorkspaceId("Member", selectedWorkspaceId)).isEmpty();
        }

        @Test
        @DisplayName("속성은 줄을 입력한 작업 공간의 엔티티에 붙는다")
        void attributeIsSavedInEditingWorkspace() throws ParseException {
            // given & when
            input("Entity Member", "id INT PK");

            // then
            assertThat(attributeRepository.findByNameAndWorkspaceId("id", editingWorkspaceId)).isPresent();
        }

        @Test
        @DisplayName("관계는 줄을 입력한 작업 공간의 엔티티를 참여자로 삼아 저장된다")
        void relationshipIsSavedInEditingWorkspace() throws ParseException {
            // given & when
            input("Entity A", "a INT PK", "Entity B", "b INT PK", "Relation R [A ONE TOTAL] -- [B MANY PARTIAL]");

            // then
            assertThat(schemaElementRepository.existsEntityOrRelationshipName("R", editingWorkspaceId)).isTrue();
            assertThat(schemaElementRepository.existsEntityOrRelationshipName("R", selectedWorkspaceId)).isFalse();
        }
    }

    /**
     * 편집 중인 작업 공간에서 화면에 보이는 줄 번호로 줄을 지운다.
     *
     * @param lineNumber 지울 줄 번호
     */
    private void delete(int lineNumber) {
        String lineId = lineQueryService.findLineByDisplayNumber(editingWorkspaceId, lineNumber).getLineId();
        orchestrator.deleteLine(editingWorkspaceId, new DeleteLineRequest(lineId));
    }

    @Nested
    @DisplayName("다른 작업 공간이 선택되어 있을 때 입력한 줄을 고치면")
    class Update {

        @Test
        @DisplayName("엔티티 이름이 줄을 입력한 작업 공간에서 바뀐다")
        void entityIsRenamedInEditingWorkspace() throws ParseException {
            // given
            input("Entity Member");

            // when
            orchestrator.upsertLine(editingWorkspaceId, new UpsertLineRequest(1, "Entity Person"));

            // then
            assertThat(entityTypeRepository.findByNameAndWorkspaceId("Person", editingWorkspaceId)).isPresent();
        }

        @Test
        @DisplayName("속성이 줄을 입력한 작업 공간에서 바뀐다")
        void attributeIsChangedInEditingWorkspace() throws ParseException {
            // given
            input("Entity Member", "id INT PK");

            // when
            orchestrator.upsertLine(editingWorkspaceId, new UpsertLineRequest(2, "code INT PK"));

            // then
            assertThat(attributeRepository.findByNameAndWorkspaceId("code", editingWorkspaceId)).isPresent();
        }

        @Test
        @DisplayName("관계의 참여자를 줄을 입력한 작업 공간의 엔티티로 바꾼다")
        void relationshipIsChangedInEditingWorkspace() throws ParseException {
            // given
            input("Entity A", "a INT PK", "Entity B", "b INT PK", "Relation R [A ONE TOTAL] -- [B MANY PARTIAL]");

            // when
            orchestrator.upsertLine(editingWorkspaceId,
                    new UpsertLineRequest(5, "Relation S [A ONE TOTAL] -- [B ONE PARTIAL]"));

            // then
            assertThat(schemaElementRepository.existsEntityOrRelationshipName("S", editingWorkspaceId)).isTrue();
        }
    }

    @Nested
    @DisplayName("다른 작업 공간이 선택되어 있을 때 줄을 지우면")
    class Delete {

        @Test
        @DisplayName("속성이 줄을 입력한 작업 공간에서 지워진다")
        void attributeIsDeletedInEditingWorkspace() throws ParseException {
            // given
            input("Entity Member", "id INT PK");

            // when
            delete(2);

            // then
            assertThat(attributeRepository.findByNameAndWorkspaceId("id", editingWorkspaceId)).isEmpty();
        }

        @Test
        @DisplayName("엔티티와 그 속성이 줄을 입력한 작업 공간에서 함께 지워진다")
        void entityIsDeletedWithAttributesInEditingWorkspace() throws ParseException {
            // given
            input("Entity Member", "id INT PK");

            // when
            delete(1);

            // then
            assertThat(entityTypeRepository.findByNameAndWorkspaceId("Member", editingWorkspaceId)).isEmpty();
            assertThat(attributeRepository.findByNameAndWorkspaceId("id", editingWorkspaceId)).isEmpty();
        }
    }
}
