package com.example.ERD_generator.application;

import com.example.ERD_generator.AbstractintegrationTest;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedDTO;
import com.example.ERD_generator.user.workSpace.workSpaceLine.dto.request.UpsertLineRequest;
import com.example.ERD_generator.application.dto.responseDTO.DiagramCommandResponse;
import com.example.ERD_generator.applicationLayer.RelationalModelCommandService;
import com.example.ERD_generator.applicationLayer.SchemaCommandService;
import com.example.ERD_generator.parser.ParserRequest;
import com.example.ERD_generator.parser.erdParser.SingleLineParser;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import com.example.ERD_generator.relationalModel.repository.SchemaTableRepository;
import com.example.ERD_generator.security.SecurityUtil;
import com.example.ERD_generator.user.Role;
import com.example.ERD_generator.user.User;
import com.example.ERD_generator.user.UserRepository;
import com.example.ERD_generator.user.workSpace.WorkSpace;
import com.example.ERD_generator.user.workSpace.WorkSpaceRepository;
import com.example.ERD_generator.user.workSpace.workSpaceLine.WorkSpaceLineEditor;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

@SpringBootTest
class SchemaCommandServiceRelationalCleanupIntegrationTest extends AbstractintegrationTest {

    @Autowired
    private SchemaCommandService schemaCommandService;

    @Autowired
    private RelationalModelCommandService relationalModelCommandService;

    @Autowired
    private SingleLineParser singleLineParser;

    @Autowired
    private SchemaTableRepository schemaTableRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private WorkSpaceRepository workSpaceRepository;

    @Autowired
    private WorkSpaceLineEditor workSpaceLineEditor;

    private MockedStatic<SecurityUtil> mockedSecurityUtil;

    @BeforeEach
    void setUp() {
        mockedSecurityUtil = Mockito.mockStatic(SecurityUtil.class);
    }

    @AfterEach
    void tearDown() {
        mockedSecurityUtil.close();
    }

    @Test
    @DisplayName("draw relational model???ㅼ떆 ?몄텧?대룄 湲곗〈 FK 援ъ“瑜?癒쇱? ?뺣━?섍퀬 ?ㅼ떆 ?앹꽦?쒕떎")
    void redrawRelationalModelAfterForeignKeyCreation() throws ParseException {
        WorkSpace workspace = createWorkspaceWithInitialLine();
        Long workspaceId = workspace.getId();

        mockedSecurityUtil.when(SecurityUtil::getCurrentUserId).thenReturn(workspace.getOwner().getId());
        mockedSecurityUtil.when(SecurityUtil::getCurrentWorkspaceId).thenReturn(workspaceId);

        upsertLine(workspaceId, 0, "Entity User");
        upsertLine(workspaceId, 1, "id INT PK");
        upsertLine(workspaceId, 2, "Entity Post");
        upsertLine(workspaceId, 3, "post_id INT PK");
        upsertLine(workspaceId, 4, "Relation Write [User ONE TOTAL] -- [Post MANY PARTIAL]");

        DiagramCommandResponse firstDraw = relationalModelCommandService.drawRelationalModel(workspaceId);
        List<String> firstTableNames = schemaTableRepository.findAllByWorkspaceId(workspaceId).stream()
                .map(SchemaTable::getTableName)
                .sorted()
                .toList();

        assertThat(firstDraw.relationalDiagram()).isNotNull();
        assertThat(firstTableNames).containsExactly("Post", "User");

        assertThatCode(() -> relationalModelCommandService.drawRelationalModel(workspaceId))
                .doesNotThrowAnyException();

        List<String> secondTableNames = schemaTableRepository.findAllByWorkspaceId(workspaceId).stream()
                .map(SchemaTable::getTableName)
                .sorted()
                .toList();

        assertThat(secondTableNames).containsExactlyElementsOf(firstTableNames);
        assertThat(schemaTableRepository.findAllByWorkspaceId(workspaceId)).hasSize(2);
    }

    private void upsertLine(Long workspaceId, int lineNumber, String content) throws ParseException {
        ParsedDTO parsedDTO = singleLineParser.parse(new ParserRequest(content, lineNumber));
        schemaCommandService.upsertLine(workspaceId, new UpsertLineRequest(lineNumber, content), parsedDTO);
    }

    private WorkSpace createWorkspaceWithInitialLine() {
        User user = User.builder()
                .email("cleanup-test@example.com")
                .password("password")
                .name("cleanup-test")
                .role(Role.USER)
                .build();

        WorkSpace workspace = WorkSpace.create(new com.example.ERD_generator.controller.workspace.dto.WorkSpaceUpsertRequest("cleanup-workspace", null, java.util.List.of()));

        user.addWorkSpace(workspace);
        user.selectWorkSpace(workspace);

        userRepository.saveAndFlush(user);
        workSpaceLineEditor.initializeLines(workspace.getId());
        return workSpaceRepository.findById(workspace.getId())
                .orElseThrow();
    }
}
