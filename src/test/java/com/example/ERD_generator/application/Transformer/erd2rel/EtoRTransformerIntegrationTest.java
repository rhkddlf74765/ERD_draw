package com.example.ERD_generator.application.Transformer.erd2rel;

import com.example.ERD_generator.AbstractintegrationTest;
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
import com.example.ERD_generator.relationalModel.repository.SchemaTableRepository;
import com.example.ERD_generator.security.SecurityUtil;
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
public class EtoRTransformerIntegrationTest extends AbstractintegrationTest {

    @Autowired
    private EtoRTransformer transformer;

    @Autowired
    EntityTypeRepository entityTypeRepository;

    @Autowired
    RelationshipRepository relationshipRepository;

    @Autowired
    private SchemaTableRepository schemaTableRepository;

    private MockedStatic<SecurityUtil> mockedSecurityUtil;
    private final Long userId = 100L;

    @BeforeEach
    void setUp() {
        mockedSecurityUtil = Mockito.mockStatic(SecurityUtil.class);
        mockedSecurityUtil.when(SecurityUtil::getCurrentUserId).thenReturn(userId);
    }

    @AfterEach
    void tearDown() {
        mockedSecurityUtil.close();
    }

    @Test
    @DisplayName("5개의 EntityType과 6개의 다양한 RelationshipType 변환 통합 테스트")
    void testFullTransformationPipeline() {
        // 1. EntityType 5개 생성
        List<EntityType> entities = new ArrayList<>();

        for (int i = 1; i <= 5; i++) {
            EntityType entity = new EntityType("Entity_" + i, userId);


            // PK
            SingleAttribute pkAttr = new SingleAttribute("id", userId, AttributeType.INT);

            pkAttr.getConstraints().add(ConstraintFactory.createConstraint(ConstraintType.PRIMARY_KEY, null));
            entity.addAttribute(pkAttr);

            // 일반 속성
            Attribute attr1 = new SingleAttribute("name", userId, AttributeType.VARCHAR);
            Attribute attr2 = new SingleAttribute("age", userId, AttributeType.INT);


            entity.addAttribute(attr1);
            entity.addAttribute(attr2);

            // Multi Attribute (새로운 테이블 생성 유발)
            MultiAttribute multiAttr = new MultiAttribute("phones", userId, AttributeType.VARCHAR);
            entity.addAttribute(multiAttr);

            // Composite Attribute (내부 속성들이 컬럼으로 풀림)
            CompositeAttribute compAttr = new CompositeAttribute("address", userId);

            attr1 = new SingleAttribute("city", userId, AttributeType.VARCHAR);
            attr2 = new SingleAttribute("zipcode", userId, AttributeType.VARCHAR);

            compAttr.addChild(attr1);
            compAttr.addChild(attr2);
            entity.addAttribute(compAttr);

            entities.add(entity);

            entityTypeRepository.save(entity);
        }

        // EntityType 변환 수행
        for (EntityType entity : entities) {
            transformer.transform(entity);
        }

        schemaTableRepository.flush();

        // Entity 변환 결과 검증
        List<SchemaTable> createdEntityTables = schemaTableRepository.findByTableNameAndUserIdIn(
                List.of("Entity_1", "Entity_2", "Entity_3", "Entity_4", "Entity_5"), userId);
        assertThat(createdEntityTables).hasSize(5);

        for (SchemaTable table : createdEntityTables) {
            assertThat(table.getColumns()).hasSize(5); // id, name, age, city, zipcode
            assertThat(table.getPrimaryKeys()).hasSize(1);
            assertThat(table.getPrimaryKeys().get(0).getName()).isEqualTo("id");
        }

        List<SchemaTable> multiTables = schemaTableRepository.findByTableNameAndUserIdIn(
                List.of("Entity_1_phones", "Entity_2_phones"), userId);
        assertThat(multiTables).hasSize(2);

        // 2. RelationshipType 6개 생성
        List<RelationshipType> relationships = new ArrayList<>();

        // Rel 1: 1:1 관계 (Entity_1 - Entity_2) -> Entity_2에 Entity_1의 FK 추가
        RelationshipType rel1 = new RelationshipType("Rel_1_to_1", userId);
        rel1.setParticipants(List.of(
                new RelationshipParticipant(Cardinality.ONE, entities.get(0), Participation.TOTAL),
                new RelationshipParticipant(Cardinality.ONE, entities.get(1), Participation.PARTIAL)
        ));
        relationships.add(rel1);

        // Rel 2: 1:N 관계 (Entity_2 - Entity_3) -> Entity_3에 Entity_2의 FK 추가
        RelationshipType rel2 = new RelationshipType("Rel_1_to_N", userId);
        rel2.setParticipants(List.of(
                new RelationshipParticipant(Cardinality.ONE, entities.get(1), Participation.PARTIAL),
                new RelationshipParticipant(Cardinality.MANY, entities.get(2), Participation.TOTAL)
        ));
        relationships.add(rel2);

        // Rel 3: N:M 관계 (Entity_3 - Entity_4) -> 교차 테이블 Rel_N_to_M 생성
        RelationshipType rel3 = new RelationshipType("Rel_N_to_M", userId);
        rel3.setParticipants(List.of(
                new RelationshipParticipant(Cardinality.MANY, entities.get(2), Participation.PARTIAL),
                new RelationshipParticipant(Cardinality.MANY, entities.get(3), Participation.PARTIAL)
        ));
        relationships.add(rel3);

        // Rel 4: N:M 관계 (Entity_4 - Entity_5) -> 교차 테이블 Rel_N_to_M_Attr 생성 및 속성 추가
        RelationshipType rel4 = new RelationshipType("Rel_N_to_M_Attr", userId);
        rel4.setParticipants(List.of(
                new RelationshipParticipant(Cardinality.MANY, entities.get(3), Participation.TOTAL),
                new RelationshipParticipant(Cardinality.MANY, entities.get(4), Participation.TOTAL)
        ));
        rel4.addAttribute(new SingleAttribute("since", userId, AttributeType.DATE));
        relationships.add(rel4);

        // Rel 5: 1:N 관계 (Entity_1 - Entity_5) -> Entity_5에 Entity_1의 FK 추가
        RelationshipType rel5 = new RelationshipType("Rel_1_to_N_Self", userId);
        rel5.setParticipants(List.of(
                new RelationshipParticipant(Cardinality.ONE, entities.get(0), Participation.TOTAL),
                new RelationshipParticipant(Cardinality.MANY, entities.get(4), Participation.PARTIAL)
        ));
        relationships.add(rel5);

        // Rel 6: N-ary (Entity_1, Entity_2, Entity_3) -> 교차 테이블 Rel_N_ary 생성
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


        // Relationship 변환 수행
        for (RelationshipType rel : relationships) {
            transformer.transform(rel);
        }

        schemaTableRepository.flush();

        // 3. 변환 결과 검증

        // 교차 테이블 검증
        List<SchemaTable> junctionTables = schemaTableRepository.findByTableNameAndUserIdIn(
                List.of("Rel_N_to_M", "Rel_N_to_M_Attr", "Rel_N_ary"), userId);
        assertThat(junctionTables).hasSize(3);

        // 교차 테이블에 속성이 잘 추가되었는지 검증
        SchemaTable nmTableWithAttr = junctionTables.stream()
                .filter(t -> t.getTableName().equals("Rel_N_to_M_Attr"))
                .findFirst().orElseThrow();
        assertThat(nmTableWithAttr.getColumns().stream().anyMatch(c -> c.getName().equals("since"))).isTrue();

        // N-ary 테이블 컬럼 수 검증 (Entity 1, 2, 3의 PK를 모두 FK로 가짐)
        SchemaTable nAryTable = junctionTables.stream()
                .filter(t -> t.getTableName().equals("Rel_N_ary"))
                .findFirst().orElseThrow();
        assertThat(nAryTable.getColumns().stream().anyMatch(c -> c.getName().equals("Entity_1.id"))).isTrue();
        assertThat(nAryTable.getColumns().stream().anyMatch(c -> c.getName().equals("Entity_2.id"))).isTrue();
        assertThat(nAryTable.getColumns().stream().anyMatch(c -> c.getName().equals("Entity_3.id"))).isTrue();

        // 1:N 테이블에 FK 추가 여부 검증 (Entity_3에 Entity_2.id 추가)
        SchemaTable entity3Table = schemaTableRepository.findByTableNameAndUserIdIn(List.of("Entity_3"), userId).get(0);
        assertThat(entity3Table.getColumns().stream().anyMatch(c -> c.getName().equals("Entity_2.id"))).isTrue();

        // 1:1 테이블에 FK 추가 여부 검증 (Entity_2에 Entity_1.id 추가)
        SchemaTable entity2Table = schemaTableRepository.findByTableNameAndUserIdIn(List.of("Entity_2"), userId).get(0);
        assertThat(entity2Table.getColumns().stream().anyMatch(c -> c.getName().equals("Entity_1.id"))).isTrue();
    }
}