package com.example.ERD_generator.pipeline;

import com.example.ERD_generator.support.AbstractIntegrationTest;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.ERDEngine.repository.SchemaElementRepository;
import com.example.ERD_generator.application.Transformer.erd2rel.EtoRTransformer;
import com.example.ERD_generator.application.Transformer.erd2rel.model.RelationalMappingResult;
import com.example.ERD_generator.user.workSpace.workSpaceLine.dto.request.UpsertLineRequest;
import com.example.ERD_generator.applicationLayer.SchemaCommandOrchestrator;
import com.example.ERD_generator.common.type.ConstraintType;
import com.example.ERD_generator.parser.erdParser.SingleLineParser;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import com.example.ERD_generator.relationalModel.domain.column.CompositeColumnGroup;
import com.example.ERD_generator.relationalModel.domain.column.ForeignKeyColumnGroup;
import com.example.ERD_generator.relationalModel.domain.column.SchemaColumn;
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
@DisplayName("복잡한 DSL의 관계형 모델 변환 파이프라인 (DB 연동)")
public class ComplexDslPipelineIntegrationTest extends AbstractIntegrationTest{

    @Autowired
    private SingleLineParser parser;

    @Autowired
    private SchemaCommandOrchestrator schemaCommandService;

    @Autowired
    private EtoRTransformer etoRTransformer;

//    @Autowired
//    private RtoSTransformer rtoSTransformer;
//
//    @Autowired
//    private SqlDialectFactory sqlDialectFactory;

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
    private Long workspaceId;
    private Long mockedUserId;

    @BeforeEach
    void setUp() {
        WorkSpace workspace = createWorkspaceWithInitialLine();
        workspaceId = workspace.getId();
        mockedUserId = workspace.getOwner().getId();
        mockedSecurityUtil = Mockito.mockStatic(SecurityUtil.class);
        mockedSecurityUtil.when(SecurityUtil::getCurrentUserId).thenReturn(mockedUserId);
        mockedSecurityUtil.when(SecurityUtil::getCurrentWorkspaceId).thenReturn(workspaceId);
    }

    @AfterEach
    void tearDown() {
        mockedSecurityUtil.close();
    }

    @Test
    @DisplayName("one-to-one relationship with composite parent PK maps to composite FK and unique group")
    void oneToOneRelationshipWithCompositeParentPkMapsToCompositeFkAndUniqueGroup() throws ParseException {
        PipelineResult result = runPipeline(
                "Entity Account",
                "tenant_id INT PK",
                "account_id INT PK",
                "Entity Profile",
                "profile_id INT PK",
                "bio VARCHAR DEFAULT 'none'",
                "Relation HasProfile [Account ONE PARTIAL] -- [Profile ONE TOTAL]"
        );

        assertThat(result.tablesByName()).containsKeys("Account", "Profile");

        SchemaTable profile = result.tablesByName().get("Profile");
        assertThat(profile.getColumns())
                .extracting(SchemaColumn::getName)
                .containsExactly("profile_id", "bio", "HasProfile.Account.tenant_id", "HasProfile.Account.account_id");

        assertThat(profile.getPrimaryKeys())
                .extracting(SchemaColumn::getName)
                .containsExactly("profile_id");

        assertThat(profile.getForeignKeyColumnGroups()).hasSize(1);
        ForeignKeyColumnGroup fkGroup = profile.getForeignKeyColumnGroups().get(0);
        assertThat(fkGroup.getGroupName()).isEqualTo("FK_Profile_HasProfile_Account");
        assertThat(fkGroup.getMembers())
                .extracting(member -> member.getLocalColumn().getName())
                .containsExactly("HasProfile.Account.tenant_id", "HasProfile.Account.account_id");
        assertThat(fkGroup.getMembers())
                .extracting(member -> member.getReferencedColumn().getName())
                .containsExactly("tenant_id", "account_id");

        assertThat(profile.getColumnByName("HasProfile.Account.tenant_id").hasConstraint(ConstraintType.UNIQUE_KEY)).isTrue();
        assertThat(profile.getColumnByName("HasProfile.Account.account_id").hasConstraint(ConstraintType.UNIQUE_KEY)).isTrue();
        assertThat(profile.getColumnByName("HasProfile.Account.tenant_id").hasConstraint(ConstraintType.NOT_NULL)).isTrue();
        assertThat(profile.getColumnByName("HasProfile.Account.account_id").hasConstraint(ConstraintType.NOT_NULL)).isTrue();

        assertThat(profile.getCompositeColumnGroups()).hasSize(1);
        CompositeColumnGroup uqGroup = profile.getCompositeColumnGroups().get(0);
        assertThat(uqGroup.getGroupName())
                .isEqualTo("UQ_Profile_HasProfile.Account.tenant_id_HasProfile.Account.account_id");
        assertThat(uqGroup.getMembers())
                .extracting(member -> member.getColumn().getName())
                .containsExactly("HasProfile.Account.tenant_id", "HasProfile.Account.account_id");

    }

    @Test
    @DisplayName("many-to-many relationship with relationship attribute maps to junction table")
    void manyToManyRelationshipWithRelationshipAttributeMapsToJunctionTable() throws ParseException {
        PipelineResult result = runPipeline(
                "Entity Student",
                "school_id INT PK",
                "student_no INT PK",
                "Entity Course",
                "dept_id INT PK",
                "course_no INT PK",
                "Relation Enroll [Student MANY TOTAL] -- [Course MANY TOTAL]",
                "grade VARCHAR"
        );

        assertThat(result.tablesByName()).containsKeys("Student", "Course", "Enroll");

        SchemaTable enroll = result.tablesByName().get("Enroll");
        assertThat(enroll.getColumns())
                .extracting(SchemaColumn::getName)
                .containsExactly(
                        "grade",
                        "Student.school_id",
                        "Student.student_no",
                        "Course.dept_id",
                        "Course.course_no"
                );

        assertThat(enroll.getPrimaryKeys())
                .extracting(SchemaColumn::getName)
                .containsExactly(
                        "Student.school_id",
                        "Student.student_no",
                        "Course.dept_id",
                        "Course.course_no"
                );

        assertThat(enroll.getForeignKeyColumnGroups()).hasSize(2);
        assertFkGroup(
                enroll.getForeignKeyColumnGroups().get(0),
                "FK_Enroll_Student",
                List.of("Student.school_id", "Student.student_no"),
                List.of("school_id", "student_no")
        );
        assertFkGroup(
                enroll.getForeignKeyColumnGroups().get(1),
                "FK_Enroll_Course",
                List.of("Course.dept_id", "Course.course_no"),
                List.of("dept_id", "course_no")
        );

    }

    @Test
    @DisplayName("n-ary relationship with attribute maps to composite PK from all participants")
    void nAryRelationshipWithAttributeMapsToCompositePkFromAllParticipants() throws ParseException {
        PipelineResult result = runPipeline(
                "Entity Supplier",
                "supplier_id INT PK",
                "Entity Part",
                "part_id INT PK",
                "Entity Project",
                "project_id INT PK",
                "Relation Supply [Supplier MANY TOTAL] -- [Part MANY TOTAL] -- [Project MANY TOTAL]",
                "quantity INT NOT NULL"
        );

        assertThat(result.tablesByName()).containsKeys("Supplier", "Part", "Project", "Supply");

        SchemaTable supply = result.tablesByName().get("Supply");
        assertThat(supply.getColumns())
                .extracting(SchemaColumn::getName)
                .containsExactly(
                        "quantity",
                        "Supplier.supplier_id",
                        "Part.part_id",
                        "Project.project_id"
                );

        assertThat(supply.getPrimaryKeys())
                .extracting(SchemaColumn::getName)
                .containsExactly("Supplier.supplier_id", "Part.part_id", "Project.project_id");

        assertThat(supply.getForeignKeyColumnGroups()).hasSize(3);
        assertFkGroup(
                supply.getForeignKeyColumnGroups().get(0),
                "FK_Supply_Supplier",
                List.of("Supplier.supplier_id"),
                List.of("supplier_id")
        );
        assertFkGroup(
                supply.getForeignKeyColumnGroups().get(1),
                "FK_Supply_Part",
                List.of("Part.part_id"),
                List.of("part_id")
        );
        assertFkGroup(
                supply.getForeignKeyColumnGroups().get(2),
                "FK_Supply_Project",
                List.of("Project.project_id"),
                List.of("project_id")
        );

    }

    @Test
    @DisplayName("3항 관계에서 ONE인 참여 엔티티의 FK는 PK에서 빠지고 NOT NULL 일반 컬럼이 된다")
    void ternaryRelationshipExcludesOneParticipantFromPrimaryKey() throws ParseException {
        // given & when
        PipelineResult result = runPipeline(
                "Entity Student",
                "sid INT PK",
                "Entity Course",
                "cid INT PK",
                "Entity Professor",
                "pid INT PK",
                "Relation Teach [Student MANY TOTAL] -- [Course MANY PARTIAL] -- [Professor ONE PARTIAL]"
        );

        // then
        SchemaTable teach = result.tablesByName().get("Teach");
        assertThat(teach.getPrimaryKeys())
                .extracting(SchemaColumn::getName)
                .containsExactly("Student.sid", "Course.cid");
        assertThat(teach.getColumnByName("Professor.pid").hasConstraint(ConstraintType.NOT_NULL)).isTrue();
        assertThat(teach.getCompositeColumnGroups()).isEmpty();
    }

    @Test
    @DisplayName("3항 관계에서 ONE이 여럿이면 마지막 ONE만 PK에서 빠지고 나머지 ONE은 복합 UNIQUE를 만든다")
    void ternaryRelationshipWithSeveralOnesAddsCompositeUnique() throws ParseException {
        // given & when
        PipelineResult result = runPipeline(
                "Entity A",
                "aid INT PK",
                "Entity B",
                "bid INT PK",
                "Entity C",
                "cid INT PK",
                "Relation R [A MANY PARTIAL] -- [B ONE PARTIAL] -- [C ONE PARTIAL]"
        );

        // then
        SchemaTable relation = result.tablesByName().get("R");
        assertThat(relation.getPrimaryKeys())
                .extracting(SchemaColumn::getName)
                .containsExactly("A.aid", "B.bid");
        assertThat(relation.getCompositeColumnGroups()).hasSize(1);
        assertThat(relation.getCompositeColumnGroups().get(0).getMembers())
                .extracting(member -> member.getColumn().getName())
                .containsExactly("A.aid", "C.cid");
    }

    @Test
    @DisplayName("같은 엔티티가 반복 참여한 3항 관계도 순번으로 FK를 구분해 변환된다")
    void ternaryRelationshipWithRepeatedEntity() throws ParseException {
        // given & when
        PipelineResult result = runPipeline(
                "Entity Doctor",
                "did INT PK",
                "Entity Patient",
                "pid INT PK",
                "Relation Referral [Doctor MANY PARTIAL] -- [Doctor MANY PARTIAL] -- [Patient MANY PARTIAL]"
        );

        // then
        assertThat(result.tablesByName().get("Referral").getPrimaryKeys())
                .extracting(SchemaColumn::getName)
                .containsExactly("Doctor_1.did", "Doctor_2.did", "Patient.pid");
    }

    @Test
    @DisplayName("multivalued attribute maps to separate owner table with owner foreign key")
    void multivaluedAttributeMapsToSeparateOwnerTableWithOwnerForeignKey() throws ParseException {
        PipelineResult result = runPipeline(
                "Entity User",
                "user_id INT PK",
                "phones VARCHAR[]"
        );

        assertThat(result.tablesByName()).containsKeys("User", "User_phones");

        SchemaTable userPhones = result.tablesByName().get("User_phones");
        assertThat(userPhones.getColumns())
                .extracting(SchemaColumn::getName)
                .containsExactlyInAnyOrder("phones", "User.user_id");

        assertThat(userPhones.getPrimaryKeys())
                .extracting(SchemaColumn::getName)
                .containsExactlyInAnyOrder("phones", "User.user_id");

        SchemaColumn ownerFk = userPhones.getColumnByName("User.user_id");
        assertThat(ownerFk).isNotNull();
        assertThat(ownerFk.hasConstraint(ConstraintType.NOT_NULL)).isTrue();
        assertThat(ownerFk.hasConstraint(ConstraintType.UNIQUE_KEY)).isFalse();

        assertThat(userPhones.getForeignKeyColumnGroups()).hasSize(1);
        assertFkGroup(
                userPhones.getForeignKeyColumnGroups().get(0),
                "FK_User_phones_User",
                List.of("User.user_id"),
                List.of("user_id")
        );

    }

    @Test
    @DisplayName("같은 두 엔티티 사이의 1:N 관계 두 개는 관계 이름으로 FK를 구분한다")
    void twoOneToManyRelationshipsBetweenSamePairUseRelationshipNames() throws ParseException {
        // given & when
        PipelineResult result = runPipeline(
                "Entity Dept",
                "did INT PK",
                "Entity Employee",
                "eid INT PK",
                "Relation WorksIn [Dept ONE PARTIAL] -- [Employee MANY TOTAL]",
                "Relation Manages [Dept ONE PARTIAL] -- [Employee MANY PARTIAL]"
        );

        // then
        SchemaTable employee = result.tablesByName().get("Employee");
        assertThat(employee.getColumns())
                .extracting(SchemaColumn::getName)
                .containsExactly("eid", "WorksIn.Dept.did", "Manages.Dept.did");
        assertThat(employee.getForeignKeyColumnGroups())
                .extracting(ForeignKeyColumnGroup::getGroupName)
                .containsExactly("FK_Employee_WorksIn_Dept", "FK_Employee_Manages_Dept");
    }

    @Test
    @DisplayName("1:N 관계의 속성은 관계 이름을 붙여 엔티티 테이블에 들어가므로 이름이 같아도 겹치지 않는다")
    void oneToManyRelationshipAttributesAreNamedByRelationship() throws ParseException {
        // given & when
        PipelineResult result = runPipeline(
                "Entity Dept",
                "did INT PK",
                "Entity Employee",
                "eid INT PK",
                "since DATE",
                "Relation WorksIn [Dept ONE PARTIAL] -- [Employee MANY TOTAL]",
                "since DATE",
                "Relation Manages [Dept ONE PARTIAL] -- [Employee MANY PARTIAL]",
                "since DATE"
        );

        // then
        SchemaTable employee = result.tablesByName().get("Employee");
        assertThat(employee.getColumns())
                .extracting(SchemaColumn::getName)
                .contains("since", "WorksIn.since", "Manages.since");
    }

    @Test
    @DisplayName("M:N 관계의 속성은 관계 자신의 테이블에 들어가므로 이름을 그대로 쓴다")
    void manyToManyRelationshipAttributeKeepsName() throws ParseException {
        // given & when
        PipelineResult result = runPipeline(
                "Entity Student",
                "sid INT PK",
                "Entity Course",
                "cid INT PK",
                "Relation Enroll [Student MANY PARTIAL] -- [Course MANY PARTIAL]",
                "grade VARCHAR"
        );

        // then
        assertThat(result.tablesByName().get("Enroll").getColumns())
                .extracting(SchemaColumn::getName)
                .contains("grade");
    }

    @Test
    @DisplayName("M:N 재귀 관계는 연결 테이블에서 순번으로 FK를 구분한다")
    void manyToManyRecursiveRelationshipUsesOccurrenceNumbers() throws ParseException {
        // given & when
        PipelineResult result = runPipeline(
                "Entity Course",
                "cid INT PK",
                "Relation Prereq [Course MANY PARTIAL] -- [Course MANY PARTIAL]"
        );

        // then
        SchemaTable prereq = result.tablesByName().get("Prereq");
        assertThat(prereq.getPrimaryKeys())
                .extracting(SchemaColumn::getName)
                .containsExactly("Course_1.cid", "Course_2.cid");
        assertThat(prereq.getForeignKeyColumnGroups())
                .extracting(ForeignKeyColumnGroup::getGroupName)
                .containsExactly("FK_Prereq_Course_1", "FK_Prereq_Course_2");
    }

    @Test
    @DisplayName("1:N 재귀 관계의 FK에는 관계 이름이 붙는다")
    void oneToManyRecursiveRelationshipUsesRelationshipName() throws ParseException {
        // given & when
        PipelineResult result = runPipeline(
                "Entity Employee",
                "eid INT PK",
                "Relation Manages [Employee ONE PARTIAL] -- [Employee MANY PARTIAL]"
        );

        // then
        SchemaTable employee = result.tablesByName().get("Employee");
        assertThat(employee.getColumns())
                .extracting(SchemaColumn::getName)
                .containsExactly("eid", "Manages.Employee.eid");
    }

    @Test
    @DisplayName("저장된 관계 줄에 참여 엔티티를 추가해 고쳐도 오류 없이 새 참여 목록이 반영된다")
    void editingSavedRelationshipLineReplacesParticipants() throws ParseException {
        // given
        String[] lines = {
                "Entity Student", "sid INT PK",
                "Entity Course", "cid INT PK",
                "Entity Professor", "pid INT PK",
                "Relation Teach [Student MANY TOTAL] -- [Course MANY PARTIAL]"
        };
        for (int i = 0; i < lines.length; i++) {
            schemaCommandService.upsertLine(workspaceId, new UpsertLineRequest(i + 1, lines[i]));
        }
        em.flush();
        em.clear();

        // when
        schemaCommandService.upsertLine(workspaceId, new UpsertLineRequest(7,
                "Relation Teach [Student MANY TOTAL] -- [Course MANY PARTIAL] -- [Professor ONE PARTIAL]"));
        em.flush();
        em.clear();

        // then
        Long relationshipId = workSpaceLineQueryService.findLineByDisplayNumber(workspaceId, 7).getSchemaElementId();
        RelationshipType teach = (RelationshipType) schemaElementRepository.findById(relationshipId).orElseThrow();
        assertThat(teach.getParticipants())
                .extracting(participant -> participant.getEntity().getName())
                .containsExactly("Student", "Course", "Professor");
    }

    private PipelineResult runPipeline(String... inputs) throws ParseException {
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

        return new PipelineResult(tablesByName);
    }

    private void assertFkGroup(
            ForeignKeyColumnGroup group,
            String expectedGroupName,
            List<String> expectedLocalColumns,
            List<String> expectedReferencedColumns
    ) {
        assertThat(group.getGroupName()).isEqualTo(expectedGroupName);
        assertThat(group.getMembers())
                .extracting(member -> member.getLocalColumn().getName())
                .containsExactlyElementsOf(expectedLocalColumns);
        assertThat(group.getMembers())
                .extracting(member -> member.getReferencedColumn().getName())
                .containsExactlyElementsOf(expectedReferencedColumns);
    }

    private WorkSpace createWorkspaceWithInitialLine() {
        User user = User.builder()
                .email("complex-dsl-test@example.com")
                .password("password")
                .name("complex-dsl-test")
                .role(Role.USER)
                .build();

        WorkSpace workspace = WorkSpace.create(new com.example.ERD_generator.controller.workspace.dto.WorkSpaceUpsertRequest("complex-dsl-workspace", null, java.util.List.of()));

        user.addWorkSpace(workspace);
        user.selectWorkSpace(workspace);

        userRepository.saveAndFlush(user);
        workSpaceLineEditor.initializeLines(workspace.getId());
        return workSpaceRepository.findById(workspace.getId()).orElseThrow();
    }

    private record PipelineResult(
            Map<String, SchemaTable> tablesByName
    ) {
    }

}
