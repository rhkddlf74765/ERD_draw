package com.example.ERD_generator.application.Transformer.erd2rel;

import com.example.ERD_generator.support.AbstractIntegrationTest;
import com.example.ERD_generator.support.TestWorkspaces;
import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipParticipant;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.CompositeAttribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.MultiAttribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.SingleAttribute;
import com.example.ERD_generator.ERDEngine.repository.EntityTypeRepository;
import com.example.ERD_generator.ERDEngine.repository.RelationshipRepository;
import com.example.ERD_generator.common.ConstraintFactory;
import com.example.ERD_generator.common.type.AttributeType;
import com.example.ERD_generator.common.type.Cardinality;
import com.example.ERD_generator.common.type.ConstraintType;
import com.example.ERD_generator.common.type.Participation;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import com.example.ERD_generator.relationalModel.domain.column.ForeignKeyColumnGroup;
import com.example.ERD_generator.relationalModel.domain.column.SchemaColumn;
import com.example.ERD_generator.relationalModel.repository.SchemaTableRepository;
import com.example.ERD_generator.security.SecurityUtil;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
@DisplayName("ERD → 관계형 모델 변환 (DB 연동)")
class EtoRTransformerIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private EtoRTransformer transformer;

    @Autowired
    private EntityTypeRepository entityTypeRepository;

    @Autowired
    private RelationshipRepository relationshipRepository;

    @Autowired
    private SchemaTableRepository schemaTableRepository;

    @Autowired
    private EntityManager em;

    private MockedStatic<SecurityUtil> mockedSecurityUtil;
    private Long userId;

    @BeforeEach
    void setUp() {
        userId = TestWorkspaces.create(em);
        mockedSecurityUtil = Mockito.mockStatic(SecurityUtil.class);
        mockedSecurityUtil.when(SecurityUtil::getCurrentWorkspaceId).thenReturn(userId);
    }

    @AfterEach
    void tearDown() {
        mockedSecurityUtil.close();
    }

    @Test
    @DisplayName("5개의 EntityType과 6개의 다양한 RelationshipType 변환 통합 테스트 - 그룹 구조 반영")
    void testFullTransformationPipeline() {
        // 1. EntityType 5개 생성
        List<EntityType> entities = new ArrayList<>();

        for (int i = 1; i <= 5; i++) {
            EntityType entity = new EntityType("Entity_" + i, userId);

            // PK
            SingleAttribute pkAttr = new SingleAttribute("id", userId, AttributeType.INT);
            pkAttr.getConstraints().add(
                    ConstraintFactory.createConstraint(ConstraintType.PRIMARY_KEY, null)
            );
            entity.addAttribute(pkAttr);

            // 일반 속성
            Attribute attr1 = new SingleAttribute("name", userId, AttributeType.VARCHAR);
            Attribute attr2 = new SingleAttribute("age", userId, AttributeType.INT);
            entity.addAttribute(attr1);
            entity.addAttribute(attr2);

            // Multi Attribute
            MultiAttribute multiAttr = new MultiAttribute("phones", userId, AttributeType.VARCHAR);
            entity.addAttribute(multiAttr);

            // Composite Attribute
            CompositeAttribute compAttr = new CompositeAttribute("address", userId);
            Attribute city = new SingleAttribute("city", userId, AttributeType.VARCHAR);
            Attribute zipcode = new SingleAttribute("zipcode", userId, AttributeType.VARCHAR);
            Attribute history = new MultiAttribute("history", userId, AttributeType.INT);
            compAttr.addChild(city);
            compAttr.addChild(zipcode);
            compAttr.addChild(history);
            entity.addAttribute(compAttr);

            entities.add(entity);
            entityTypeRepository.save(entity);
        }

        // 2. EntityType -> Relational 변환
        for (EntityType entity : entities) {
            transformer.transform(entity);
        }

        schemaTableRepository.flush();
        em.clear();

        // 3. Entity 변환 결과 검증
        List<SchemaTable> createdEntityTables = schemaTableRepository.findByTableNameAndWorkspaceIdIn(
                List.of("Entity_1", "Entity_2", "Entity_3", "Entity_4", "Entity_5"),
                userId
        );

        assertThat(createdEntityTables).hasSize(5);

        for (SchemaTable table : createdEntityTables) {
            assertThat(table.getColumns())
                    .extracting(SchemaColumn::getName)
                    .contains("id", "name", "age", "city", "zipcode");

            assertThat(table.hasPrimaryKey()).isTrue();
            assertThat(table.getPrimaryKeys())
                    .extracting(SchemaColumn::getName)
                    .containsExactly("id");
        }

        // Multi Attribute 테이블 일부 샘플 확인
        List<SchemaTable> multiTables = schemaTableRepository.findByTableNameAndWorkspaceIdIn(
                List.of("Entity_1_phones", "Entity_2_phones", "Entity_1_history", "Entity_2_history"),
                userId
        );
        assertThat(multiTables).hasSize(4);

        SchemaTable compositeChildMultiTable = schemaTableRepository
                .findByTableNameAndWorkspaceId("Entity_1_history", userId)
                .orElseThrow();

        assertThat(compositeChildMultiTable.getColumns().stream().map(SchemaColumn::getName))
                .contains("history", "Entity_1.id");

        // 4. RelationshipType 6개 생성
        List<RelationshipType> relationships = new ArrayList<>();

        // Rel 1: 1:1 (Entity_1 - Entity_2)
        RelationshipType rel1 = new RelationshipType("Rel_1_to_1", userId);
        rel1.setParticipants(List.of(
                new RelationshipParticipant(Cardinality.ONE, entities.get(0), Participation.PARTIAL),
                new RelationshipParticipant(Cardinality.ONE, entities.get(1), Participation.TOTAL)
        ));
        relationships.add(rel1);

        // Rel 2: 1:N (Entity_2 - Entity_3)
        RelationshipType rel2 = new RelationshipType("Rel_1_to_N", userId);
        rel2.setParticipants(List.of(
                new RelationshipParticipant(Cardinality.ONE, entities.get(1), Participation.PARTIAL),
                new RelationshipParticipant(Cardinality.MANY, entities.get(2), Participation.TOTAL)
        ));
        relationships.add(rel2);

        // Rel 3: N:M (Entity_3 - Entity_4)
        RelationshipType rel3 = new RelationshipType("Rel_N_to_M", userId);
        rel3.setParticipants(List.of(
                new RelationshipParticipant(Cardinality.MANY, entities.get(2), Participation.PARTIAL),
                new RelationshipParticipant(Cardinality.MANY, entities.get(3), Participation.PARTIAL)
        ));
        relationships.add(rel3);

        // Rel 4: N:M + 속성
        RelationshipType rel4 = new RelationshipType("Rel_N_to_M_Attr", userId);
        rel4.setParticipants(List.of(
                new RelationshipParticipant(Cardinality.MANY, entities.get(3), Participation.TOTAL),
                new RelationshipParticipant(Cardinality.MANY, entities.get(4), Participation.TOTAL)
        ));
        rel4.addAttribute(new SingleAttribute("since", userId, AttributeType.DATE));
        relationships.add(rel4);

        // Rel 5: 1:N (Entity_1 - Entity_5)
        RelationshipType rel5 = new RelationshipType("Rel_1_to_N_Self", userId);
        rel5.setParticipants(List.of(
                new RelationshipParticipant(Cardinality.ONE, entities.get(0), Participation.TOTAL),
                new RelationshipParticipant(Cardinality.MANY, entities.get(4), Participation.PARTIAL)
        ));
        relationships.add(rel5);

        // Rel 6: N-ary (Entity_1, Entity_2, Entity_3)
        RelationshipType rel6 = new RelationshipType("Rel_N_ary", userId);
        rel6.setParticipants(List.of(
                new RelationshipParticipant(Cardinality.MANY, entities.get(0), Participation.PARTIAL),
                new RelationshipParticipant(Cardinality.ONE, entities.get(1), Participation.PARTIAL),
                new RelationshipParticipant(Cardinality.MANY, entities.get(2), Participation.PARTIAL)
        ));
        relationships.add(rel6);

        relationships.forEach(rel -> {
            rel.updateMappingType();
            relationshipRepository.save(rel);
        });

        // 5. RelationshipType -> Relational 변환
        for (RelationshipType rel : relationships) {
            transformer.transform(rel);
        }

        schemaTableRepository.flush();
        em.clear();

        // 6. 변환 결과 검증

        // (1) 교차 테이블 존재 여부 확인
        List<SchemaTable> junctionTables = schemaTableRepository.findByTableNameAndWorkspaceIdIn(
                List.of("Rel_N_to_M", "Rel_N_to_M_Attr", "Rel_N_ary"),
                userId
        );
        assertThat(junctionTables).hasSize(3);

        // (2) N:M + 속성 테이블 검증
        SchemaTable nmTableWithAttr = schemaTableRepository
                .findByTableNameAndWorkspaceId("Rel_N_to_M_Attr", userId)
                .orElseThrow();

        assertThat(nmTableWithAttr.getColumns().stream().map(SchemaColumn::getName))
                .contains("since");

        assertThat(nmTableWithAttr.getForeignKeyColumnGroups()).hasSize(2);
        assertThat(nmTableWithAttr.hasPrimaryKey()).isTrue();

        // (3) N-ary 테이블 검증
        SchemaTable nAryTable = schemaTableRepository
                .findByTableNameAndWorkspaceId("Rel_N_ary", userId)
                .orElseThrow();

        assertThat(nAryTable.getColumns().stream().map(SchemaColumn::getName))
                .contains("Entity_1.id", "Entity_2.id", "Entity_3.id");

        assertThat(nAryTable.getForeignKeyColumnGroups()).hasSize(3);
        assertThat(nAryTable.hasPrimaryKey()).isTrue();

        // Entity_2가 ONE이므로 (Entity_1, Entity_3) 조합마다 Entity_2는 하나다. Entity_2의 FK는 PK에서 빠진다
        assertThat(nAryTable.getPrimaryKeys().stream().map(SchemaColumn::getName))
                .containsExactly("Entity_1.id", "Entity_3.id");

        // (4) 1:N 관계 검증 - Entity_3에 Entity_2.id FK 추가
        SchemaTable entity3Table = schemaTableRepository
                .findByTableNameAndWorkspaceId("Entity_3", userId)
                .orElseThrow();

        assertThat(entity3Table.getColumns().stream().map(SchemaColumn::getName))
                .contains("Rel_1_to_N.Entity_2.id");

        assertThat(entity3Table.getForeignKeyColumnGroups()).hasSize(1);

        ForeignKeyColumnGroup entity3FkGroup = entity3Table.getForeignKeyColumnGroups().get(0);
        assertThat(entity3FkGroup.getReferencedTable().getTableName()).isEqualTo("Entity_2");
        assertThat(entity3FkGroup.getMembers().stream()
                .map(member -> member.getLocalColumn().getName()))
                .containsExactly("Rel_1_to_N.Entity_2.id");

        // 1:N이므로 단일 FK 컬럼에 UNIQUE는 없어야 함
        SchemaColumn entity3FkColumn = entity3Table.getColumnByName("Rel_1_to_N.Entity_2.id");
        assertThat(entity3FkColumn).isNotNull();
        assertThat(entity3FkColumn.hasConstraint(ConstraintType.UNIQUE_KEY)).isFalse();

        // (5) 1:1 관계 검증 - TOTAL 쪽인 Entity_2에 Entity_1.id FK 추가
        SchemaTable entity2Table = schemaTableRepository
                .findByTableNameAndWorkspaceId("Entity_2", userId)
                .orElseThrow();

        assertThat(entity2Table.getColumns().stream().map(SchemaColumn::getName))
                .contains("Rel_1_to_1.Entity_1.id");

        assertThat(entity2Table.getForeignKeyColumnGroups()).hasSize(1);

        ForeignKeyColumnGroup entity2FkGroup = entity2Table.getForeignKeyColumnGroups().get(0);
        assertThat(entity2FkGroup.getReferencedTable().getTableName()).isEqualTo("Entity_1");

        SchemaColumn entity2FkColumn = entity2Table.getColumnByName("Rel_1_to_1.Entity_1.id");
        assertThat(entity2FkColumn).isNotNull();

        // 1:1이면 단일 FK 컬럼에 UNIQUE가 붙는 현재 구조를 검증
        assertThat(entity2FkColumn.hasConstraint(ConstraintType.UNIQUE_KEY)).isTrue();

        // TOTAL 쪽이 FK를 가지므로 FK는 비어 있을 수 없다
        assertThat(entity2FkColumn.hasConstraint(ConstraintType.NOT_NULL)).isTrue();
    }
}
