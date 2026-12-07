package com.example.ERD_generator.user.workSpace;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.ERD_generator.applicationLayer.RelationalModelRegenerationUseCase;
import com.example.ERD_generator.applicationLayer.SchemaCommandOrchestrator;
import com.example.ERD_generator.controller.workspace.dto.WorkspaceCreateRequest;
import com.example.ERD_generator.security.SecurityUtil;
import com.example.ERD_generator.sql.domain.dialect.SqlDialect;
import com.example.ERD_generator.support.AbstractIntegrationTest;
import com.example.ERD_generator.user.Role;
import com.example.ERD_generator.user.User;
import com.example.ERD_generator.user.UserRepository;
import com.example.ERD_generator.user.workSpace.workSpaceLine.dto.request.UpsertLineRequest;
import java.text.ParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * 작업 공간을 지우면 딸린 데이터가 DB 외래 키(ON DELETE CASCADE)로 함께 지워지는지 검증한다(V3).
 * 미뤄 둔 외래 키 검사는 커밋 때 동작하므로, 이 테스트는 트랜잭션으로 감싸지 않고 서비스 호출마다 커밋한다.
 */
@DisplayName("작업 공간 삭제 시 딸린 데이터 삭제")
class WorkspaceDeleteCascadeIntegrationTest extends AbstractIntegrationTest {

    /** workspace_id로 작업 공간에 딸린 최상위 테이블. */
    private static final List<String> WORKSPACE_TABLES = List.of(
            "script_line", "schema_element", "schema_table", "erd_diagram", "relational_diagram",
            "schema_model_state", "relational_model_state", "erd_diagram_favorite_style");

    /** 부모 행이 없는 하위 행을 세는 쿼리. 이름은 실패 메시지에 쓴다. */
    private static final Map<String, String> ORPHAN_QUERIES = new LinkedHashMap<>();

    static {
        ORPHAN_QUERIES.put("schema_column", "select count(*) from schema_column where table_id not in (select id from schema_table)");
        ORPHAN_QUERIES.put("primary_key_group", "select count(*) from primary_key_group where table_id not in (select id from schema_table)");
        ORPHAN_QUERIES.put("foreign_key_column_group", "select count(*) from foreign_key_column_group where table_id not in (select id from schema_table)");
        ORPHAN_QUERIES.put("column_group", "select count(*) from column_group where id not in (select id from primary_key_group union select id from foreign_key_column_group union select id from composite_column_group)");
        ORPHAN_QUERIES.put("attribute_constraint", "select count(*) from attribute_constraint where attribute_id is null and column_id is null");
        ORPHAN_QUERIES.put("entity_element", "select count(*) from entity_element where id not in (select id from schema_element)");
        ORPHAN_QUERIES.put("relation_element", "select count(*) from relation_element where id not in (select id from schema_element)");
        ORPHAN_QUERIES.put("attribute_element", "select count(*) from attribute_element where id not in (select id from schema_element)");
        ORPHAN_QUERIES.put("relationship_participant", "select count(*) from relationship_participant where relation_id not in (select id from relation_element)");
        ORPHAN_QUERIES.put("erd_diagram_node", "select count(*) from erd_diagram_node where erd_diagram_id not in (select id from erd_diagram)");
        ORPHAN_QUERIES.put("erd_diagram_edge", "select count(*) from erd_diagram_edge where erd_diagram_id not in (select id from erd_diagram)");
    }

    private static final List<String> LIBRARY_LINES = List.of(
            "Entity Member",
            "id INT PK",
            "name VARCHAR NOT NULL",
            "COMPOSITE Address",
            "Address.city VARCHAR",
            "phones VARCHAR[]",
            "Entity Book",
            "isbn VARCHAR PK",
            "Relation Borrows [Member ONE PARTIAL] -- [Book MANY TOTAL]");

    @Autowired
    private WorkSpaceLifecycleService lifecycleService;

    @Autowired
    private SchemaCommandOrchestrator schemaCommandOrchestrator;

    @Autowired
    private RelationalModelRegenerationUseCase relationalModelRegeneration;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long userId;

    private MockedStatic<SecurityUtil> securityUtil;

    /**
     * 테스트마다 새 사용자를 만든다. 트랜잭션을 되돌리지 않으므로 이메일이 겹치지 않게 한다.
     * 줄 저장 서비스가 로그인 사용자를 SecurityUtil로 읽으므로 그 값을 이 사용자로 고정한다.
     */
    @BeforeEach
    void setUp() {
        User user = User.builder()
                .email("cascade-" + UUID.randomUUID() + "@example.com")
                .password("password")
                .name("cascade-test")
                .role(Role.USER)
                .build();
        userId = userRepository.save(user).getId();
        securityUtil = Mockito.mockStatic(SecurityUtil.class);
        securityUtil.when(SecurityUtil::getCurrentUserId).thenReturn(userId);
    }

    /**
     * SecurityUtil 고정을 푼다.
     */
    @AfterEach
    void tearDown() {
        securityUtil.close();
    }

    @Test
    @DisplayName("작업 공간을 지우면 그 작업 공간의 줄, 스키마, 관계형 테이블, 다이어그램이 남지 않는다")
    void deletingWorkspaceRemovesOwnedData() throws ParseException {
        // given
        Long workspaceId = createLibraryWorkspace("library");
        assertThat(countRows("schema_table", workspaceId)).isPositive();

        // when
        lifecycleService.deleteWorkspace(userId, workspaceId);

        // then
        for (String table : WORKSPACE_TABLES) {
            assertThat(countRows(table, workspaceId)).as(table).isZero();
        }
        for (Map.Entry<String, String> orphan : ORPHAN_QUERIES.entrySet()) {
            assertThat(jdbcTemplate.queryForObject(orphan.getValue(), Long.class)).as(orphan.getKey()).isZero();
        }
    }

    @Test
    @DisplayName("작업 공간을 지워도 다른 작업 공간의 데이터는 그대로 남는다")
    void deletingWorkspaceKeepsOtherWorkspace() throws ParseException {
        // given
        Long deleted = createLibraryWorkspace("deleted");
        Long kept = createLibraryWorkspace("kept");
        Map<String, Long> before = countAll(kept);

        // when
        lifecycleService.deleteWorkspace(userId, deleted);

        // then
        assertThat(countAll(kept)).isEqualTo(before);
    }

    @Test
    @DisplayName("관계형 모델을 다시 만들어도 지난 모델의 컬럼 그룹 행이 남지 않는다")
    void regeneratingRelationalModelLeavesNoColumnGroup() throws ParseException {
        // given
        Long workspaceId = createLibraryWorkspace("regenerate");
        schemaCommandOrchestrator.upsertLine(workspaceId, new UpsertLineRequest(LIBRARY_LINES.size() + 1, "title VARCHAR"));

        // when
        relationalModelRegeneration.regenerate(userId, workspaceId);

        // then
        assertThat(jdbcTemplate.queryForObject(ORPHAN_QUERIES.get("column_group"), Long.class)).isZero();
    }

    @Test
    @DisplayName("관계가 가리키는 엔티티만 지우면 커밋 때 외래 키 위반으로 막힌다")
    void deletingReferencedEntityAloneIsRejected() throws ParseException {
        // given
        Long workspaceId = createLibraryWorkspace("guard");
        Long entityId = jdbcTemplate.queryForObject("""
                select p.entity_id from relationship_participant p
                join schema_element e on e.id = p.entity_id
                where e.workspace_id = ? limit 1
                """, Long.class, workspaceId);

        // when & then
        assertThatThrownBy(() -> jdbcTemplate.update("delete from entity_element where id = ?", entityId))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThat(jdbcTemplate.queryForObject(
                "select count(*) from entity_element where id = ?", Long.class, entityId)).isOne();
    }

    /**
     * 도서관 예제 줄을 넣고 관계형 모델까지 만든 작업 공간을 준비한다. 서비스 호출마다 커밋된다.
     *
     * @param name 작업 공간 이름
     * @return 작업 공간 id
     * @throws ParseException 예제 줄이 문법에 맞지 않는 경우
     */
    private Long createLibraryWorkspace(String name) throws ParseException {
        Long workspaceId = lifecycleService.createWorkspace(userId, new WorkspaceCreateRequest(name, SqlDialect.POSTGRESQL)).id();
        securityUtil.when(SecurityUtil::getCurrentWorkspaceId).thenReturn(workspaceId);
        for (int i = 0; i < LIBRARY_LINES.size(); i++) {
            schemaCommandOrchestrator.upsertLine(workspaceId, new UpsertLineRequest(i + 1, LIBRARY_LINES.get(i)));
        }
        relationalModelRegeneration.regenerate(userId, workspaceId);
        return workspaceId;
    }

    /**
     * 최상위 테이블마다 그 작업 공간의 행 수를 센다.
     *
     * @param workspaceId 작업 공간 id
     * @return 테이블 이름 → 행 수
     */
    private Map<String, Long> countAll(Long workspaceId) {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (String table : WORKSPACE_TABLES) {
            counts.put(table, countRows(table, workspaceId));
        }
        return counts;
    }

    /**
     * 한 테이블에서 그 작업 공간의 행 수를 센다.
     *
     * @param table 테이블 이름 (WORKSPACE_TABLES 중 하나)
     * @param workspaceId 작업 공간 id
     * @return 행 수
     */
    private long countRows(String table, Long workspaceId) {
        return jdbcTemplate.queryForObject("select count(*) from " + table + " where workspace_id = ?", Long.class, workspaceId);
    }
}
