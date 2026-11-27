package com.example.ERD_generator.pipeline;

import com.example.ERD_generator.support.AbstractIntegrationTest;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.ERDEngine.repository.SchemaElementRepository;
import com.example.ERD_generator.application.Transformer.erd2rel.EtoRTransformer;
import com.example.ERD_generator.application.Transformer.erd2rel.model.RelationalMappingResult;
import com.example.ERD_generator.applicationLayer.SqlGenerationApplicationService;
import com.example.ERD_generator.user.workSpace.workSpaceLine.dto.request.UpsertLineRequest;
import com.example.ERD_generator.applicationLayer.SchemaCommandOrchestrator;
import com.example.ERD_generator.parser.erdParser.SingleLineParser;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import com.example.ERD_generator.sql.domain.dialect.SqlDialect;
import com.example.ERD_generator.sql.domain.generation.SqlGeneratedContent;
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
@DisplayName("DSL에서 SQL 생성까지 파이프라인 (DB 연동)")
class DslToSqlGenerationEngineIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private SingleLineParser parser;

    @Autowired
    private SchemaCommandOrchestrator schemaCommandService;

    @Autowired
    private EtoRTransformer etoRTransformer;

    @Autowired
    private SqlGenerationApplicationService sqlGenerationApplicationService;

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
    @DisplayName("DSL lines create schema elements, persist relational model, and generate SQL")
    void dslLinesCreateSchemaElementsPersistRelationalModelAndGenerateSql() throws ParseException {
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
            int lineNumber = i + 1;
            schemaCommandService.upsertLine(workspaceId, new UpsertLineRequest(lineNumber, inputs[i]));
            Long elementId = workSpaceLineQueryService.findLineByDisplayNumber(workspaceId, lineNumber).getSchemaElementId();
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

        SqlGeneratedContent generatedContent =
                sqlGenerationApplicationService.generateSql(mockedUserId, workspaceId);
        String generatedSql = String.join("\n", generatedContent.statements());

        assertThat(generatedSql)
                .contains("CREATE TABLE \"User\"")
                .contains("\"id\" INTEGER")
                .contains("\"name\" VARCHAR NOT NULL")
                .contains("PRIMARY KEY (\"id\")")
                .contains("CREATE TABLE \"Post\"")
                .contains("\"post_id\" INTEGER")
                .contains("\"title\" VARCHAR")
                .contains("\"Write.User.id\" INTEGER")
                .contains("PRIMARY KEY (\"post_id\")")
                .contains("ALTER TABLE \"Post\" ADD CONSTRAINT")
                .contains("FOREIGN KEY (\"Write.User.id\") REFERENCES \"User\" (\"id\")");
    }

    @Test
    @DisplayName("3항 관계에서 ONE이 여럿이면 생성 SQL에 나머지 ONE의 복합 UNIQUE 제약이 나온다")
    void ternaryRelationshipWithSeveralOnesGeneratesCompositeUnique() throws ParseException {
        // given
        mockedSecurityUtil.when(SecurityUtil::getCurrentUserId).thenReturn(mockedUserId);
        mockedSecurityUtil.when(SecurityUtil::getCurrentWorkspaceId).thenReturn(workspaceId);
        transformAll(
                "Entity A",
                "aid INT PK",
                "Entity B",
                "bid INT PK",
                "Entity C",
                "cid INT PK",
                "Relation R [A MANY PARTIAL] -- [B ONE PARTIAL] -- [C ONE PARTIAL]"
        );

        // when
        String generatedSql = String.join("\n",
                sqlGenerationApplicationService.generateSql(mockedUserId, workspaceId).statements());

        // then
        assertThat(generatedSql)
                .contains("PRIMARY KEY (\"A.aid\", \"B.bid\")")
                .contains("UNIQUE (\"A.aid\", \"C.cid\")");
    }

    @Test
    @DisplayName("줄을 입력한 뒤 관계 모델 다이어그램을 열지 않고 바로 SQL을 만들어도 현재 스키마가 반영된다")
    void sqlReflectsSchemaWithoutOpeningRelationalDiagram() throws ParseException {
        // given
        mockedSecurityUtil.when(SecurityUtil::getCurrentUserId).thenReturn(mockedUserId);
        mockedSecurityUtil.when(SecurityUtil::getCurrentWorkspaceId).thenReturn(workspaceId);
        String[] inputs = {"Entity Member", "mid INT PK", "nick VARCHAR"};
        for (int i = 0; i < inputs.length; i++) {
            schemaCommandService.upsertLine(workspaceId, new UpsertLineRequest(i + 1, inputs[i]));
        }

        // when
        String generatedSql = String.join("\n",
                sqlGenerationApplicationService.generateSql(mockedUserId, workspaceId).statements());

        // then
        assertThat(generatedSql)
                .contains("CREATE TABLE \"Member\"")
                .contains("\"nick\" VARCHAR");
    }

    /**
     * DSL 줄을 차례로 입력하고, 만들어진 엔티티와 관계를 관계형 모델로 변환해 저장한다.
     *
     * @param inputs 입력할 DSL 줄
     * @throws ParseException 파싱 실패 시
     */
    private void transformAll(String... inputs) throws ParseException {
        List<SchemaElement> createdElements = new ArrayList<>();
        for (int i = 0; i < inputs.length; i++) {
            int lineNumber = i + 1;
            schemaCommandService.upsertLine(workspaceId, new UpsertLineRequest(lineNumber, inputs[i]));
            Long elementId = workSpaceLineQueryService.findLineByDisplayNumber(workspaceId, lineNumber).getSchemaElementId();
            SchemaElement element = schemaElementRepository.findById(elementId).orElseThrow();
            if (!(element instanceof Attribute)) {
                createdElements.add(element);
            }
        }

        for (SchemaElement element : createdElements) {
            etoRTransformer.transform(element);
        }

        em.flush();
        em.clear();
    }

    private WorkSpace createWorkspace() {
        User user = User.builder()
                .email("dsl-to-sql-test@example.com")
                .password("password")
                .name("dsl-to-sql-test")
                .role(Role.USER)
                .build();

        WorkSpace workspace = WorkSpace.create(new com.example.ERD_generator.controller.workspace.dto.WorkSpaceUpsertRequest("dsl-to-sql-workspace", SqlDialect.POSTGRESQL, java.util.List.of()));

        user.addWorkSpace(workspace);
        user.selectWorkSpace(workspace);

        userRepository.saveAndFlush(user);
        workSpaceLineEditor.initializeLines(workspace.getId());
        return workSpaceRepository.findById(workspace.getId()).orElseThrow();
    }
}
