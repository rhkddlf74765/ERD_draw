package com.example.ERD_generator;

import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.ERDEngine.repository.SchemaElementRepository;
import com.example.ERD_generator.application.Transformer.erd2rel.EtoRTransformer;
import com.example.ERD_generator.application.Transformer.erd2rel.model.RelationalMappingResult;
import com.example.ERD_generator.application.Transformer.rel2Sql.RtoSTransformer;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlDialect;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlDialectFactory;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlDialectType;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlGenerationContext;
import com.example.ERD_generator.user.workSpace.workSpaceLine.dto.request.UpsertLineRequest;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedDTO;
import com.example.ERD_generator.applicationLayer.LineSchemaCommandService;
import com.example.ERD_generator.parser.ParserRequest;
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
public class ComplexDslPipelineIntegrationTest extends AbstractintegrationTest{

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
    private Long workspaceId;
    private Long mockedUserId;

    @BeforeEach
    void setUp() {
        WorkSpace workspace = createWorkspaceWithInitialLine();
        workspaceId = workspace.getId();
        mockedUserId = workspace.getOwner().getId();
        mockedSecurityUtil = Mockito.mockStatic(SecurityUtil.class);
        mockedSecurityUtil.when(SecurityUtil::getCurrentUserId).thenReturn(mockedUserId);
    }

    @AfterEach
    void tearDown() {
        mockedSecurityUtil.close();
    }

    @Test
    @DisplayName("one-to-one with composite parent PK generates composite FK and unique group")
    void oneToOne_withCompositeParentPk_generatesCompositeFkAndCompositeUnique() throws ParseException {
        PipelineResult result = runPipeline(
                "Entity Account",
                "tenant_id INT PK",
                "account_id INT PK",
                "Entity Profile",
                "profile_id INT PK",
                "bio VARCHAR DEFAULT 'none'",
                "Relation HasProfile [Account ONE TOTAL] -- [Profile ONE PARTIAL]"
        );

        assertThat(result.tablesByName()).containsKeys("Account", "Profile");

        SchemaTable profile = result.tablesByName().get("Profile");
        assertThat(profile.getColumns())
                .extracting(SchemaColumn::getName)
                .containsExactly("profile_id", "bio", "Account.tenant_id", "Account.account_id");

        assertThat(profile.getPrimaryKeys())
                .extracting(SchemaColumn::getName)
                .containsExactly("profile_id");

        assertThat(profile.getForeignKeyColumnGroups()).hasSize(1);
        ForeignKeyColumnGroup fkGroup = profile.getForeignKeyColumnGroups().get(0);
        assertThat(fkGroup.getGroupName()).isEqualTo("FK_Profile_Account");
        assertThat(fkGroup.getMembers())
                .extracting(member -> member.getLocalColumn().getName())
                .containsExactly("Account.tenant_id", "Account.account_id");
        assertThat(fkGroup.getMembers())
                .extracting(member -> member.getReferencedColumn().getName())
                .containsExactly("tenant_id", "account_id");

        assertThat(profile.getColumnByName("Account.tenant_id").hasConstraint(ConstraintType.UNIQUE_KEY)).isTrue();
        assertThat(profile.getColumnByName("Account.account_id").hasConstraint(ConstraintType.UNIQUE_KEY)).isTrue();

        assertThat(profile.getCompositeColumnGroups()).hasSize(1);
        CompositeColumnGroup uqGroup = profile.getCompositeColumnGroups().get(0);
        assertThat(uqGroup.getGroupName())
                .isEqualTo("UQ_Profile_Account.tenant_id_Account.account_id");
        assertThat(uqGroup.getMembers())
                .extracting(member -> member.getColumn().getName())
                .containsExactly("Account.tenant_id", "Account.account_id");

        String profileSql = result.sqlByTable().get("Profile");
        assertThat(profileSql)
                .contains("CREATE TABLE `Profile`")
                .contains("`profile_id` INT")
                .contains("`bio` VARCHAR(255) DEFAULT 'none'")
                .contains("CONSTRAINT `PK_Profile` PRIMARY KEY (`profile_id`)")
                .contains("CONSTRAINT `UQ_Profile_Account.tenant_id_Account.account_id` UNIQUE (`Account.tenant_id`, `Account.account_id`)")
                .contains("ALTER TABLE `Profile` ADD CONSTRAINT `FK_Profile_Account`")
                .contains("FOREIGN KEY (`Account.tenant_id`, `Account.account_id`) REFERENCES `Account` (`tenant_id`, `account_id`)");
    }

    @Test
    @DisplayName("many-to-many with relationship attribute and composite parents generates junction table")
    void manyToMany_withRelationshipAttribute_andCompositeParents_generatesJunctionTable() throws ParseException {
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

        String enrollSql = result.sqlByTable().get("Enroll");
        assertThat(enrollSql)
                .contains("CREATE TABLE `Enroll`")
                .contains("`grade` VARCHAR(255)")
                .contains("`Student.school_id` INT NOT NULL")
                .contains("`Student.student_no` INT NOT NULL")
                .contains("`Course.dept_id` INT NOT NULL")
                .contains("`Course.course_no` INT NOT NULL")
                .contains("CONSTRAINT `PK_Enroll` PRIMARY KEY (`Student.school_id`, `Student.student_no`, `Course.dept_id`, `Course.course_no`)")
                .contains("ALTER TABLE `Enroll` ADD CONSTRAINT `FK_Enroll_Student`")
                .contains("FOREIGN KEY (`Student.school_id`, `Student.student_no`) REFERENCES `Student` (`school_id`, `student_no`)")
                .contains("ALTER TABLE `Enroll` ADD CONSTRAINT `FK_Enroll_Course`")
                .contains("FOREIGN KEY (`Course.dept_id`, `Course.course_no`) REFERENCES `Course` (`dept_id`, `course_no`)");
    }

    @Test
    @DisplayName("n-ary relationship with attribute generates composite PK from all participants")
    void nAry_withRelationshipAttribute_generatesCompositePkFromAllParticipants() throws ParseException {
        PipelineResult result = runPipeline(
                "Entity Supplier",
                "supplier_id INT PK",
                "Entity Part",
                "part_id INT PK",
                "Entity Project",
                "project_id INT PK",
                "Relation Supply [Supplier MANY TOTAL] + [Part MANY TOTAL] -- [Project MANY TOTAL]",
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

        String supplySql = result.sqlByTable().get("Supply");
        assertThat(supplySql)
                .contains("CREATE TABLE `Supply`")
                .contains("`quantity` INT NOT NULL")
                .contains("CONSTRAINT `PK_Supply` PRIMARY KEY (`Supplier.supplier_id`, `Part.part_id`, `Project.project_id`)")
                .contains("ALTER TABLE `Supply` ADD CONSTRAINT `FK_Supply_Supplier`")
                .contains("ALTER TABLE `Supply` ADD CONSTRAINT `FK_Supply_Part`")
                .contains("ALTER TABLE `Supply` ADD CONSTRAINT `FK_Supply_Project`");
    }

    @Test
    @DisplayName("multivalued attribute documents current behavior")
    void multivaluedAttribute_documentsCurrentBehavior() throws ParseException {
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

        String userPhonesSql = result.sqlByTable().get("User_phones");
        assertThat(userPhonesSql)
                .contains("CREATE TABLE `User_phones`")
                .contains("`phones` VARCHAR(255)")
                .contains("`User.user_id` INT NOT NULL")
                .doesNotContain("`User.user_id` INT NOT NULL UNIQUE")
                .contains("CONSTRAINT `PK_User_phones` PRIMARY KEY (`User.user_id`, `phones`)")
                .contains("ALTER TABLE `User_phones` ADD CONSTRAINT `FK_User_phones_User`")
                .contains("FOREIGN KEY (`User.user_id`) REFERENCES `User` (`user_id`)");
    }

    private PipelineResult runPipeline(String... inputs) throws ParseException {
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

        SqlDialect dialect = sqlDialectFactory.get(SqlDialectType.MYSQL);
        Map<String, String> sqlByTable = new LinkedHashMap<>();
        for (SchemaTable table : tablesByName.values()) {
            sqlByTable.put(
                    table.getTableName(),
                    rtoSTransformer.transformToSql(new SqlGenerationContext(table, dialect))
            );
        }

        return new PipelineResult(tablesByName, sqlByTable);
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
            Map<String, SchemaTable> tablesByName,
            Map<String, String> sqlByTable
    ) {
    }

}
