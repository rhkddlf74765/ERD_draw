package com.example.ERD_generator.ERDEngine.service;

import com.example.ERD_generator.AbstractintegrationTest;
import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipParticipant;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.CompositeAttribute;
import com.example.ERD_generator.ERDEngine.repository.AttributeRepository;
import com.example.ERD_generator.ERDEngine.repository.EntityTypeRepository;
import com.example.ERD_generator.ERDEngine.repository.RelationshipRepository;
import com.example.ERD_generator.common.type.AttributeType;
import com.example.ERD_generator.security.SecurityUtil;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mockStatic;

@SpringBootTest
@Transactional
public class AttributeServiceTest extends AbstractintegrationTest {

    @Autowired
    private AttributeService attributeService;
    @Autowired
    private RelationshipService relationshipService;
    @Autowired
    private AttributeRepository attributeRepository;
    @Autowired
    private EntityTypeRepository entityTypeRepository;
    @Autowired
    private RelationshipRepository relationshipRepository;
    @Autowired
    private EntityTypeService entityTypeService;

    private final Long TEST_USER_ID = 1000L;
    private EntityType entity;
    private Attribute attr;

    private MockedStatic<SecurityUtil> mockedSecurity;

    @BeforeEach
    void setUp() {

        mockedSecurity = mockStatic(SecurityUtil.class);
        mockedSecurity.when(SecurityUtil::getCurrentUserId).thenReturn(TEST_USER_ID);

        // Given: 엔티티와 속성 생성
        entity = entityTypeService.createEntityType("TestUser");
        attr = attributeService.createSingleAttribute("email", AttributeType.VARCHAR);

        attributeRepository.saveAndFlush(attr);

        // When: 엔티티에 속성 주입
        attributeService.injectAttributeToParent(entity, attr);

        entityTypeRepository.saveAndFlush(entity);
    }

    @AfterEach
    void tearDown() {
        if (mockedSecurity != null) {
            mockedSecurity.close();
        }
    }

    @Test
    @DisplayName("속성 생성 및 부모 엔티티 주입 테스트")
    void injectAttributeToParentTest() {


        // Then: 부모 조회를 통해 관계 검증 (재귀 쿼리 테스트 포함)
        SchemaElement parent = attributeService.getParent(attr.getId());
        assertThat(parent.getId()).isEqualTo(entity.getId());
        assertThat(parent.getName()).isEqualTo("TestUser");

    }

    @Test
    @DisplayName("RelationshipType에 속성 주입 및 부모 관계 조회 테스트")
    void injectRelationshipTypeTest() {

        // 1. 관계(Relationship) 생성에 필요한 엔티티들 준비
        EntityType e1 = entityTypeService.createEntityType("User");
        EntityType e2 = entityTypeService.createEntityType("Product");

        // 2. RelationshipType 생성 및 저장
        // (RelationshipService의 createRelationship 로직에 따라 참여자 설정 필요)
        com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipParticipant p1 =
                new com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipParticipant(com.example.ERD_generator.common.type.Cardinality.ONE, e1,  com.example.ERD_generator.common.type.Participation.TOTAL);
        com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipParticipant p2 =
                new com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipParticipant(com.example.ERD_generator.common.type.Cardinality.MANY,e2 ,com.example.ERD_generator.common.type.Participation.PARTIAL);

        List<RelationshipParticipant> pList = new ArrayList<>(java.util.List.of(p1, p2));

        com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType relationship =
                relationshipService.createRelationship("Buy", pList);

        // 3. 관계에 주입할 속성 생성 및 저장 (ID 생성을 위해 saveAndFlush)
        Attribute relAttr = attributeService.createSingleAttribute("purchaseDate", AttributeType.DATE);
        attributeRepository.saveAndFlush(relAttr);

        // 4. 관계에 속성 주입
        attributeService.injectAttributeToParent(relationship, relAttr);

        relationshipRepository.saveAndFlush(relationship);

        // 6. 검증: 속성 ID로 최상위 부모인 RelationshipType을 찾을 수 있는지 확인
        SchemaElement rootParent = attributeService.getParent(relAttr.getId());

        assertThat(rootParent).isNotNull();
        assertThat(rootParent).isInstanceOf(com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType.class);
        assertThat(rootParent.getId()).isEqualTo(relationship.getId());
        assertThat(rootParent.getName()).isEqualTo("Buy");

    }

    @Test
    @DisplayName("MultiValued Attribute 생성 테스트")
    void createMultiAttributeTest() {

        // createMultiAttribute 호출
        Attribute multiAttr = attributeService.createMultiAttribute("phones", AttributeType.VARCHAR);

        assertThat(multiAttr).isInstanceOf(com.example.ERD_generator.ERDEngine.Domain.attribute.MultiAttribute.class);
        assertThat(multiAttr.getName()).isEqualTo("phones");

    }

    @Test
    @DisplayName("CompositeAttribute에 제약조건 주입 시 예외 발생 테스트")
    void injectConstraintsToCompositeAttributeFailTest() {
        // CompositeAttribute는 제약조건을 가질 수 없으므로 IllegalArgumentException이 발생해야 함
        Attribute composite = attributeService.createCompositeAttribute("Address");
        java.util.List<com.example.ERD_generator.ERDEngine.Domain.Constraints.Constraint> constraints = java.util.Collections.emptyList();

        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class, () -> {
            attributeService.injectConstraintsToAttribute(composite, constraints);
        });
    }

    @Test
    @DisplayName("속성 ID로 객체 조회 테스트 (getAttribute)")
    void getAttributeTest() {

        Attribute saved = attributeRepository.saveAndFlush(attr);
        Attribute found = attributeService.getAttribute(saved.getId());

        assertThat(found.getId()).isEqualTo(saved.getId());

    }

    @Test
    @DisplayName("부모(EntityType)에서 이름으로 속성 조회 테스트")
    void getAttributeFromParentByNameTest() {

        Attribute found = attributeService.getAttributeFromParentByName("email", entity);
        assertThat(found.getName()).isEqualTo("email");

    }

    @Test
    @DisplayName("EntityType에 속한 속성 삭제 테스트 (deleteAttribute)")
    void deleteAttributeFromEntityTest() {

        // 1. 관계 설정 및 저장
        Long attrId = attr.getId();

        // 2. 삭제 실행
        attributeService.deleteAttribute(attrId);

        // 3. 검증: DB에서 삭제되었는지 확인
        org.junit.jupiter.api.Assertions.assertThrows(com.example.ERD_generator.exception.schemaException.AttributeNotFoundException.class, () -> {
            attributeService.getAttribute(attrId);
        });

    }

    @Test
    @DisplayName("CompositeAttribute에 속한 자식 속성 삭제 테스트")
    void deleteChildAttributeFromCompositeTest() {

        // 1. 트리 구조 생성: Entity -> Composite(Address) -> Child(City)
        Attribute composite = attributeService.createCompositeAttribute("Address");
        Attribute child = attributeService.createSingleAttribute("City", AttributeType.VARCHAR);

        attributeRepository.saveAndFlush(composite);
        attributeRepository.saveAndFlush(child);

        attributeService.addChildAttributeToComposite(composite, child);
        attributeService.injectAttributeToParent(entity, composite);
        entityTypeRepository.saveAndFlush(entity);

        // 2. 자식 속성 삭제 실행
        attributeService.deleteAttribute(child.getId());

        // 3. 검증: 자식 속성만 삭제되었는지 확인
        assertThat(attributeRepository.findById(child.getId())).isEmpty();
        assertThat(attributeRepository.findById(composite.getId())).isPresent();

    }

    @Test
    @DisplayName("중첩된 복합 속성 트리에서 부모 조회 테스트")
    void nestedCompositeAttributeParentTest() {
        // 1. 최상위 루트 엔티티 생성
        EntityType userEntity = entityTypeService.createEntityType("User");

        // 2. 중간 계층: 복합 속성(Address) 생성 및 저장
        Attribute addressAttr = attributeService.createCompositeAttribute("Address");
        attributeRepository.saveAndFlush(addressAttr); // ID 생성 및 DB 반영

        // 3. 최하단 계층: 일반 속성(City) 생성 및 저장
        Attribute cityAttr = attributeService.createSingleAttribute("City", AttributeType.VARCHAR);
        attributeRepository.saveAndFlush(cityAttr); // ID 생성 및 DB 반영

        // 4. 트리 구조 연결: City -> Address -> User
        // City를 Address의 자식으로 추가
        attributeService.addChildAttributeToComposite(addressAttr, cityAttr);
        // Address를 User 엔티티의 속성으로 주입
        attributeService.injectAttributeToParent(userEntity, addressAttr);

        // 5. 변경된 연관관계(parent_attribute_id 등)를 DB에 물리적으로 반영
        // 이 과정이 있어야 네이티브 재귀 쿼리가 계층을 타고 올라갈 수 있습니다.
        entityTypeRepository.saveAndFlush(userEntity);
        attributeRepository.saveAndFlush(addressAttr);

        // 6. 검증: 최하위 자식인 'City'의 ID로 부모 'User' 엔티티를 찾을 수 있는지 확인
        SchemaElement rootParent = attributeService.getParent(cityAttr.getId());

        assertThat(rootParent).isNotNull();
        assertThat(rootParent.getId()).isEqualTo(userEntity.getId());
        assertThat(rootParent.getName()).isEqualTo("User");

    }

    @Test
    @DisplayName("복합 속성(Composite) 자식 추가 테스트")
    void compositeAttributeChildTest() {

        Attribute parentAttr = attributeService.createCompositeAttribute("Address");
        Attribute childAttr = attributeService.createSingleAttribute("City", AttributeType.VARCHAR);

        attributeService.addChildAttributeToComposite(parentAttr, childAttr);

        assertThat(((CompositeAttribute)parentAttr).getChildAttributes()).contains(childAttr);
    }


}
