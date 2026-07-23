package com.example.ERD_generator;

import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.ERDEngine.repository.SchemaElementRepository;
import com.example.ERD_generator.application.Transformer.erd2rel.EtoRTransformer;
import com.example.ERD_generator.application.Transformer.erd2rel.model.RelationalMappingResult;
import com.example.ERD_generator.application.Transformer.rel2Sql.RtoSTransformer;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.*;
import com.example.ERD_generator.user.workSpace.workSpaceLine.dto.request.UpsertLineRequest;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedDTO;
import com.example.ERD_generator.applicationLayer.LineSchemaCommandService;
import com.example.ERD_generator.parser.ParserRequest;
import com.example.ERD_generator.parser.erdParser.SingleLineParser;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import com.example.ERD_generator.security.SecurityUtil;
import com.example.ERD_generator.user.Role;
import com.example.ERD_generator.user.User;
import com.example.ERD_generator.user.UserRepository;
import com.example.ERD_generator.user.workSpace.WorkSpace;
import com.example.ERD_generator.user.workSpace.WorkSpaceRepository;
import com.example.ERD_generator.user.workSpace.workSpaceLine.WorkSpaceLineEditor;
import com.example.ERD_generator.user.workSpace.workSpaceLine.WorkSpaceLineQueryService;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.text.ParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class DslToSqlIntegrationTest extends AbstractintegrationTest {

    @Autowired
    private SingleLineParser parser;

    @Autowired
    private LineSchemaCommandService schemaCommandService;

    @Autowired
    private EtoRTransformer etoRTransformer;

    @Autowired
    private RtoSTransformer rtoSTransformer;

    @Autowired
    private SqlDialectFactory sqlDialectFactory;

    @Autowired
    private EntityManager em;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private WorkSpaceRepository workSpaceRepository;

    @Autowired
    private WorkSpaceLineQueryService workSpaceLineQueryService;

    @Autowired
    private WorkSpaceLineEditor workSpaceLineEditor;

    @Autowired
    private SchemaElementRepository schemaElementRepository;

    private MockedStatic<SecurityUtil> mockedSecurityUtil;
    private Long mockedUserId;
    private Long workspaceId;

    @BeforeEach
    void setUp() {
        WorkSpace workspace = createWorkspace();
        mockedUserId = workspace.getOwner().getId();
        workspaceId = workspace.getId();
        mockedSecurityUtil = Mockito.mockStatic(SecurityUtil.class);
    }

    @AfterEach
    void tearDown() {
        mockedSecurityUtil.close();
    }

    @Test
    @DisplayName("full pipeline converts DSL to ERD, relational model, and SQL")
    void fullPipelineTest() throws ParseException {
        mockedSecurityUtil.when(SecurityUtil::getCurrentUserId).thenReturn(mockedUserId);
        mockedSecurityUtil.when(SecurityUtil::getCurrentWorkspaceId).thenReturn(workspaceId);

        String[] inputs = {
                "Entity User",
                "id INT PK",
                "name VARCHAR NOT NULL",
                "Entity Post",
                "post_id INT PK",
                "title VARCHAR",
                "Relation Write [User ONE TOTAL] -- [Post MANY PARTIAL]"
        };

        List<SchemaElement> createdElements = new ArrayList<>();
        for (int i = 0; i < inputs.length; i++) {
            schemaCommandService.upsertLine(workspaceId, new UpsertLineRequest(i, inputs[i]));
            Long elementId = workSpaceLineQueryService.findLineByDisplayNumber(workspaceId, i).getSchemaElementId();
            SchemaElement element = schemaElementRepository.findById(elementId).orElseThrow();
            if (!(element instanceof Attribute)) {
                createdElements.add(element);
            }
        }

        List<RelationalMappingResult> mappingResults = new ArrayList<>();
        for (SchemaElement element : createdElements) {
            mappingResults.add(etoRTransformer.transform(element));
        }

        em.flush();
        em.clear();

        Map<String, SchemaTable> tablesByName = new LinkedHashMap<>();
        for (RelationalMappingResult result : mappingResults) {
            for (SchemaTable table : result.getCreatedTables()) {
                tablesByName.put(table.getTableName(), table);
            }
        }

        assertThat(tablesByName).containsKeys("User", "Post");

        SqlDialect dialect = sqlDialectFactory.get(SqlDialectType.MYSQL);

        String userSql = rtoSTransformer.transformToSql(
                new SqlGenerationContext(tablesByName.get("User"), dialect)
        );
        String postSql = rtoSTransformer.transformToSql(
                new SqlGenerationContext(tablesByName.get("Post"), dialect)
        );

        assertThat(userSql)
                .contains("CREATE TABLE `User`")
                .contains("`id` INT")
                .contains("`name` VARCHAR(255) NOT NULL")
                .contains("CONSTRAINT `PK_User` PRIMARY KEY (`id`)");

        assertThat(postSql)
                .contains("CREATE TABLE `Post`")
                .contains("`post_id` INT")
                .contains("`title` VARCHAR(255)")
                .contains("`User.id` INT")
                .contains("CONSTRAINT `PK_Post` PRIMARY KEY (`post_id`)")
                .contains("ALTER TABLE `Post` ADD CONSTRAINT `FK_Post_User`")
                .contains("FOREIGN KEY (`User.id`) REFERENCES `User` (`id`)");
    }

    private WorkSpace createWorkspace() {
        User user = User.builder()
                .email("dsl-to-sql-test@example.com")
                .password("password")
                .name("dsl-to-sql-test")
                .role(Role.USER)
                .build();

        WorkSpace workspace = WorkSpace.create(new com.example.ERD_generator.controller.workspace.dto.WorkSpaceUpsertRequest("dsl-to-sql-workspace", null, java.util.List.of()));

        user.addWorkSpace(workspace);
        user.selectWorkSpace(workspace);

        userRepository.saveAndFlush(user);
        workSpaceLineEditor.initializeLines(workspace.getId());
        return workSpaceRepository.findById(workspace.getId()).orElseThrow();
    }
}
