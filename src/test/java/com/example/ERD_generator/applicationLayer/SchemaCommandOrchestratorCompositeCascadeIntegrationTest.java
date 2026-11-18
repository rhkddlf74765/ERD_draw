package com.example.ERD_generator.applicationLayer;

import com.example.ERD_generator.support.AbstractIntegrationTest;
import com.example.ERD_generator.application.dto.responseDTO.LineAndDiagramCommandResponse;
import com.example.ERD_generator.controller.workspace.dto.WorkSpaceUpsertRequest;
import com.example.ERD_generator.security.SecurityUtil;
import com.example.ERD_generator.user.Role;
import com.example.ERD_generator.user.User;
import com.example.ERD_generator.user.UserRepository;
import com.example.ERD_generator.user.workSpace.WorkSpace;
import com.example.ERD_generator.user.workSpace.WorkSpaceRepository;
import com.example.ERD_generator.user.workSpace.workSpaceLine.WorkSpaceLineEditor;
import com.example.ERD_generator.user.workSpace.workSpaceLine.WorkSpaceLineQueryService;
import com.example.ERD_generator.user.workSpace.workSpaceLine.domain.WorkSpaceLine;
import com.example.ERD_generator.user.workSpace.workSpaceLine.dto.request.DeleteLineRequest;
import com.example.ERD_generator.user.workSpace.workSpaceLine.dto.request.UpsertLineRequest;
import java.text.ParseException;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
@DisplayName("복합 속성 삭제 전파와 스키마 명령 조율 (DB 연동)")
class SchemaCommandOrchestratorCompositeCascadeIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private SchemaCommandOrchestrator schemaCommandOrchestrator;

    @Autowired
    private WorkSpaceLineQueryService lineQueryService;

    @Autowired
    private WorkSpaceLineEditor lineEditor;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private WorkSpaceRepository workSpaceRepository;

    private MockedStatic<SecurityUtil> mockedSecurityUtil;
    private Long workspaceId;
    private Long userId;

    @BeforeEach
    void setUp() {
        WorkSpace workspace = createWorkspaceWithInitialLine();
        workspaceId = workspace.getId();
        userId = workspace.getOwner().getId();

        mockedSecurityUtil = Mockito.mockStatic(SecurityUtil.class);
        mockedSecurityUtil.when(SecurityUtil::getCurrentUserId).thenReturn(userId);
        mockedSecurityUtil.when(SecurityUtil::getCurrentWorkspaceId).thenReturn(workspaceId);
    }

    @AfterEach
    void tearDown() {
        mockedSecurityUtil.close();
    }

    @Test
    @DisplayName("COMPOSITE parent line and only child line are deleted together when the only child attribute line is deleted")
    void compositeParentLineAndOnlyChildLineAreDeletedTogetherWhenOnlyChildAttributeLineIsDeleted() throws Exception {
        upsert(1, "Entity User");
        upsert(2, "id INT PK");
        WorkSpaceLine compositeLine = lineAfterUpsert(3, "COMPOSITE cc");
        WorkSpaceLine childLine = lineAfterUpsert(4, "cc.CCC INT");

        LineAndDiagramCommandResponse response =
                schemaCommandOrchestrator.deleteLine(
                        workspaceId,
                        new DeleteLineRequest(childLine.getLineId())
                );

        assertThat(response.lineResult())
                .isInstanceOf(LineCommandResult.LineDeleted.class);

        LineCommandResult.LineDeleted lineResult =
                (LineCommandResult.LineDeleted) response.lineResult();

        assertThat(lineResult.deletedLineIds())
                .contains(childLine.getLineId(), compositeLine.getLineId());
        assertThat(response.diagramResult().removedNodeIds())
                .hasSizeGreaterThanOrEqualTo(2);
    }

    @Test
    @DisplayName("COMPOSITE parent delete cascades to all child attribute lines and diagram nodes")
    void compositeParentDeleteCascadesToAllChildAttributeLinesAndDiagramNodes() throws Exception {
        upsert(1, "Entity User");
        WorkSpaceLine compositeLine = lineAfterUpsert(2, "COMPOSITE cc");
        WorkSpaceLine firstChildLine = lineAfterUpsert(3, "cc.CCC INT");
        WorkSpaceLine secondChildLine = lineAfterUpsert(4, "cc.CCCC INT");

        LineAndDiagramCommandResponse response =
                schemaCommandOrchestrator.deleteLine(
                        workspaceId,
                        new DeleteLineRequest(compositeLine.getLineId())
                );

        assertThat(response.lineResult())
                .isInstanceOf(LineCommandResult.LineDeleted.class);

        LineCommandResult.LineDeleted lineResult =
                (LineCommandResult.LineDeleted) response.lineResult();

        assertThat(lineResult.deletedLineIds())
                .contains(
                        compositeLine.getLineId(),
                        firstChildLine.getLineId(),
                        secondChildLine.getLineId()
                );
        assertThat(response.diagramResult().removedNodeIds())
                .hasSizeGreaterThanOrEqualTo(3);
    }

    @Test
    @DisplayName("PK attribute creation returns underlined ERD node")
    void pkAttributeCreationReturnsUnderlinedErdNode() throws Exception {
        upsert(1, "Entity User");

        LineAndDiagramCommandResponse response =
                schemaCommandOrchestrator.upsertLine(
                        workspaceId,
                        new UpsertLineRequest(2, "bb INT PK")
                );

        assertThat(response.diagramResult().addedNodes())
                .singleElement()
                .satisfies(node ->
                        assertThat(node.labelUnderline())
                                .isTrue()
                );
    }

    @Test
    @DisplayName("PK constraint update toggles ERD attribute underline in place")
    void pkConstraintUpdateTogglesErdAttributeUnderlineInPlace() throws Exception {
        upsert(1, "Entity User");
        lineAfterUpsert(2, "aa INT");

        LineAndDiagramCommandResponse addPrimaryKeyResponse =
                schemaCommandOrchestrator.upsertLine(
                        workspaceId,
                        new UpsertLineRequest(2, "aa INT PK")
                );

        assertThat(addPrimaryKeyResponse.diagramResult().changedNodes())
                .singleElement()
                .satisfies(node ->
                        assertThat(node.labelUnderline())
                                .isTrue()
                );

        LineAndDiagramCommandResponse removePrimaryKeyResponse =
                schemaCommandOrchestrator.upsertLine(
                        workspaceId,
                        new UpsertLineRequest(2, "aa INT")
                );

        assertThat(removePrimaryKeyResponse.diagramResult().changedNodes())
                .singleElement()
                .satisfies(node ->
                        assertThat(node.labelUnderline())
                                .isFalse()
                );
    }

    private void upsert(int lineNumber, String content) throws ParseException {
        schemaCommandOrchestrator.upsertLine(
                workspaceId,
                new UpsertLineRequest(lineNumber, content)
        );
    }

    private WorkSpaceLine lineAfterUpsert(int lineNumber, String content) throws ParseException {
        upsert(lineNumber, content);
        return lineQueryService.findLineByDisplayNumber(workspaceId, lineNumber);
    }

    private WorkSpace createWorkspaceWithInitialLine() {
        User user = User.builder()
                .email("composite-cascade-test@example.com")
                .password("password")
                .name("composite-cascade-test")
                .role(Role.USER)
                .build();

        WorkSpace workspace = WorkSpace.create(
                new WorkSpaceUpsertRequest(
                        "composite-cascade-workspace",
                        null,
                        List.of()
                )
        );

        user.addWorkSpace(workspace);
        user.selectWorkSpace(workspace);

        userRepository.saveAndFlush(user);
        lineEditor.initializeLines(workspace.getId());
        return workSpaceRepository.findById(workspace.getId()).orElseThrow();
    }
}
