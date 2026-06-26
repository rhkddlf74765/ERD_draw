package com.example.ERD_generator.application;

import com.example.ERD_generator.AbstractintegrationTest;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedDTO;
import com.example.ERD_generator.user.workSpace.workSpaceLine.dto.request.LineCommandRequest;
import com.example.ERD_generator.application.dto.responseDTO.DiagramCommandResponse;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlDialectType;
import com.example.ERD_generator.applicationLayer.RelationalModelCommandService;
import com.example.ERD_generator.applicationLayer.SchemaCommandService;
import com.example.ERD_generator.applicationLayer.SqlCommandService;
import com.example.ERD_generator.parser.erdParser.SingleLineParser;
import com.example.ERD_generator.security.SecurityUtil;
import com.example.ERD_generator.user.Role;
import com.example.ERD_generator.user.User;
import com.example.ERD_generator.user.UserRepository;
import com.example.ERD_generator.user.workSpace.WorkSpace;
import com.example.ERD_generator.user.workSpace.WorkSpaceRepository;
import java.text.ParseException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class SchemaCommandServiceSqlIntegrationTest extends AbstractintegrationTest {

    @Autowired
    private SchemaCommandService schemaCommandService;

    @Autowired
    private RelationalModelCommandService relationalModelCommandService;

    @Autowired
    private SqlCommandService sqlCommandService;

    @Autowired
    private SingleLineParser singleLineParser;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private WorkSpaceRepository workSpaceRepository;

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
    @DisplayName("draw 이후 getSql은 workspace의 relational tables를 SQL 문자열로 반환한다")
    void getSql_returnsSqlForGeneratedTables() throws ParseException {
        WorkSpace workspace = createWorkspaceWithInitialLine();
        Long workspaceId = workspace.getId();

        mockedSecurityUtil.when(SecurityUtil::getCurrentUserId).thenReturn(workspace.getOwner().getId());
        mockedSecurityUtil.when(SecurityUtil::getCurrentWorkspaceId).thenReturn(workspaceId);

        createLine(workspaceId, 0, "Entity User");
        createLine(workspaceId, 1, "id INT PK");
        createLine(workspaceId, 2, "name VARCHAR NOT NULL");
        createLine(workspaceId, 3, "Entity Post");
        createLine(workspaceId, 4, "post_id INT PK");
        createLine(workspaceId, 5, "Relation Write [User ONE TOTAL] -- [Post MANY PARTIAL]");

        relationalModelCommandService.drawRelationalModel(workspaceId);
        DiagramCommandResponse response = sqlCommandService.getSql(workspaceId);

        assertThat(response.sqlContent()).isNotBlank();
        assertThat(response.sqlContent()).contains("CREATE TABLE `User`");
        assertThat(response.sqlContent()).contains("CREATE TABLE `Post`");
        assertThat(response.sqlContent()).contains("CONSTRAINT `PK_User` PRIMARY KEY (`id`)");
    }

    @Test
    @DisplayName("workspace sql dialect가 POSTGRESQL이면 getSql은 해당 dialect 기준 SQL을 반환한다")
    void getSql_usesWorkspaceSqlDialect() throws ParseException {
        WorkSpace workspace = createWorkspaceWithInitialLine();
        workspace.setSqlDialect(SqlDialectType.POSTGRESQL);
        workSpaceRepository.saveAndFlush(workspace);
        Long workspaceId = workspace.getId();

        mockedSecurityUtil.when(SecurityUtil::getCurrentUserId).thenReturn(workspace.getOwner().getId());
        mockedSecurityUtil.when(SecurityUtil::getCurrentWorkspaceId).thenReturn(workspaceId);

        createLine(workspaceId, 0, "Entity User");
        createLine(workspaceId, 1, "id INT PK");

        relationalModelCommandService.drawRelationalModel(workspaceId);
        DiagramCommandResponse response = sqlCommandService.getSql(workspaceId);

        assertThat(response.sqlContent()).contains("CREATE TABLE \"User\"");
        assertThat(response.sqlContent()).contains("CONSTRAINT \"PK_User\" PRIMARY KEY (\"id\")");
    }

    private void createLine(Long workspaceId, int lineNumber, String content) throws ParseException {
        ParsedDTO parsedDTO = singleLineParser.parse(content, lineNumber);
        schemaCommandService.createLine(workspaceId, new LineCommandRequest(lineNumber, content), parsedDTO);
    }

    private WorkSpace createWorkspaceWithInitialLine() {
        User user = User.builder()
                .email("sql-test@example.com")
                .password("password")
                .name("sql-test")
                .role(Role.USER)
                .build();

        WorkSpace workspace = WorkSpace.builder()
                .name("sql-workspace")
                .selected(true)
                .build();

        user.addWorkSpace(workspace);
        user.selectWorkSpace(workspace);
        workspace.addLine(new WorkSpaceLine(0, "", 0));

        userRepository.saveAndFlush(user);
        return workSpaceRepository.findById(workspace.getId()).orElseThrow();
    }
}
