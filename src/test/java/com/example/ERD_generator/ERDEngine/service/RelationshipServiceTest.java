package com.example.ERD_generator.ERDEngine.service;

import com.example.ERD_generator.AbstractintegrationTest;
import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationMappingType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipParticipant;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.ERDEngine.repository.RelationshipRepository;
import com.example.ERD_generator.common.type.AttributeType;
import com.example.ERD_generator.common.type.Cardinality;
import com.example.ERD_generator.common.type.Participation;
import com.example.ERD_generator.security.SecurityUtil;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mockStatic;

@SpringBootTest
@Transactional
public class RelationshipServiceTest extends AbstractintegrationTest {

    @Autowired
    private RelationshipService relationshipService;
    @Autowired
    private EntityTypeService entityTypeService;
    @Autowired
    private AttributeService attributeService;
    @Autowired
    private RelationshipRepository relationshipRepository;

    private final Long TEST_USER_ID = 1L;
    private MockedStatic<SecurityUtil> mockedSecurity;
    private EntityType userEntity;
    private EntityType productEntity;

    @BeforeEach
    void setUp() {
        // SecurityUtil 정적 모킹 시작
        mockedSecurity = mockStatic(SecurityUtil.class);
        mockedSecurity.when(SecurityUtil::getCurrentUserId).thenReturn(TEST_USER_ID);

        // 기본 엔티티 생성
        userEntity = entityTypeService.createEntityType("User");
        productEntity = entityTypeService.createEntityType("Product");
    }

    @AfterEach
    void tearDown() {
        // 모킹 종료 (필수)
        if (mockedSecurity != null) {
            mockedSecurity.close();
        }
    }

    @Test
    @DisplayName("관계(Relationship) 생성 및 참여자 설정 테스트")
    void createRelationshipTest() {
        // 참여자 설정
        RelationshipParticipant p1 = new RelationshipParticipant(Cardinality.ONE, userEntity, Participation.TOTAL);
        RelationshipParticipant p2 = new RelationshipParticipant(Cardinality.MANY, productEntity, Participation.PARTIAL);

        // When: 관계 생성
        RelationshipType rel = relationshipService.createRelationship("Write", List.of(p1, p2));

        // Then
        assertThat(rel.getId()).isNotNull();
        assertThat(rel.getName()).isEqualTo("Write");
        assertThat(rel.getParticipants()).hasSize(2);

    }

    @Test
    @DisplayName("N-ary 관계(3개 이상 엔티티) 생성 및 역할 검증 테스트")
    void createNAryRelationshipTest() {
        // 1. 3개의 엔티티 준비
        EntityType e1 = entityTypeService.createEntityType("User");
        EntityType e2 = entityTypeService.createEntityType("Product");
        EntityType e3 = entityTypeService.createEntityType("Store");

        // 2. 3명의 참여자 생성 (N-ary)
        RelationshipParticipant p1 = new RelationshipParticipant(Cardinality.MANY, e1, Participation.PARTIAL);
        RelationshipParticipant p2 = new RelationshipParticipant(Cardinality.MANY, e2, Participation.PARTIAL);
        RelationshipParticipant p3 = new RelationshipParticipant(Cardinality.MANY, e3, Participation.PARTIAL);

        // 3. 관계 생성 및 참여자 설정
        RelationshipType nAryRel = new RelationshipType("SupplyChain", TEST_USER_ID);
        nAryRel.setParticipants(java.util.List.of(p1, p2, p3)); // 내부에서 updateMappingType() 호출

        // 4. 검증
        // 맵핑 타입이 N_ARY인지 확인
        assertThat(nAryRel.getMappingType()).isEqualTo(RelationMappingType.N_ARY);

        // 모든 참여자가 DOMINANT 역할을 가지는지 확인
        assertThat(nAryRel.getParticipants()).hasSize(3);
        boolean allDominant = nAryRel.getParticipants().stream()
                .allMatch(p -> p.getRoleType() == com.example.ERD_generator.common.type.RelationRoleType.DOMINANT);
        assertThat(allDominant).isTrue();

        // getDominants() 메서드가 3개를 모두 반환하는지 확인
        assertThat(nAryRel.getDominants()).hasSize(3);
    }

    @Test
    @DisplayName("N-ary 관계에서 참여자가 2명 미만일 때 예외 발생 테스트")
    void nAryValidationFailTest() {
        RelationshipType invalidRel = new RelationshipType("Invalid", TEST_USER_ID);
        EntityType e1 = entityTypeService.createEntityType("User");

        RelationshipParticipant p1 = new RelationshipParticipant(Cardinality.ONE, e1, Participation.TOTAL);

        // 참여자가 1명뿐인 리스트 설정 시 IllegalArgumentException 발생 확인
        assertThrows(IllegalArgumentException.class, () -> {
            invalidRel.setParticipants(java.util.List.of(p1));
        });
    }

    @Test
    @DisplayName("N:M 관계 맵핑 타입 업데이트 테스트")
    void updateMappingTypeManyToManyTest() {
        RelationshipType rel = new RelationshipType("ManyManyRel", TEST_USER_ID);
        RelationshipParticipant p1 = new RelationshipParticipant(Cardinality.MANY, userEntity, Participation.PARTIAL);
        RelationshipParticipant p2 = new RelationshipParticipant(Cardinality.MANY, productEntity, Participation.PARTIAL);

        rel.setParticipants(List.of(p1, p2)); // 내부에서 updateMappingType 호출

        assertThat(rel.getMappingType()).isEqualTo(RelationMappingType.MANY_TO_MANY);
        assertThat(rel.getDominants()).hasSize(2);
    }

    @Test
    @DisplayName("1:N 관계 맵핑 타입 및 Subordinate 결정 테스트")
    void updateMappingTypeOneToManyTest() {
        RelationshipType rel = new RelationshipType("OneManyRel", TEST_USER_ID);
        // User(1) : Product(N)
        RelationshipParticipant p1 = new RelationshipParticipant(Cardinality.ONE, userEntity, Participation.PARTIAL);
        RelationshipParticipant p2 = new RelationshipParticipant(Cardinality.MANY, productEntity, Participation.PARTIAL);

        rel.setParticipants(List.of(p1, p2));

        assertThat(rel.getMappingType()).isEqualTo(RelationMappingType.ONE_TO_MANY);
        assertThat(rel.getSubordinate().getEntity().getName()).isEqualTo("Product"); // Many쪽이 Subordinate
    }

    @Test
    @DisplayName("RelationshipType 속성 추가 및 중복 검증 테스트")
    void relationshipAttributeTest() {
        RelationshipType rel = new RelationshipType("TestRel", TEST_USER_ID);
        Attribute attr = attributeService.createSingleAttribute("createdAt", AttributeType.DATE);

        rel.addAttribute(attr);
        assertThat(rel.getAttributes()).contains(attr);
        assertThat(rel.getAttributeByName("createdAt")).isNotNull();

        // 중복 이름 추가 시 예외 발생
        Attribute duplicateAttr = attributeService.createSingleAttribute("createdAt", AttributeType.VARCHAR);
        assertThrows(IllegalArgumentException.class, () -> rel.addAttribute(duplicateAttr));
    }

    @Test
    @DisplayName("RelationshipType 속성 삭제 테스트")
    void deleteAttributeTest() {
        RelationshipType rel = new RelationshipType("TestRel", TEST_USER_ID);
        Attribute attr = attributeService.createSingleAttribute("createdAt", AttributeType.DATE);
        rel.addAttribute(attr);

        boolean deleted = rel.deleteAttribute(attr);
        assertThat(deleted).isTrue();
        assertThat(rel.getAttributes()).isEmpty();
    }

    // --- RelationshipService 테스트 ---

    @Test
    @DisplayName("관계 삭제(deleteRelationship) 테스트")
    void deleteRelationshipTest() {
        // 1. 관계 생성
        RelationshipParticipant p1 = new RelationshipParticipant(Cardinality.ONE, userEntity, Participation.TOTAL);
        RelationshipParticipant p2 = new RelationshipParticipant(Cardinality.MANY, productEntity, Participation.PARTIAL);
        RelationshipType rel = relationshipService.createRelationship("Orders", List.of(p1, p2));
        Long relId = rel.getId();

        // 2. 삭제
        relationshipService.deleteRelationship(relId);

        // 3. 검증
        assertThat(relationshipRepository.findById(relId)).isEmpty();
    }

    @Test
    @DisplayName("엔티티 관련 모든 관계 삭제(deleteRelationshipByEntity) 테스트")
    void deleteRelationshipByEntityTest() {
        // 1. User 엔티티가 포함된 관계 생성
        RelationshipParticipant p1 = new RelationshipParticipant(Cardinality.MANY, userEntity, Participation.PARTIAL);
        RelationshipParticipant p2 = new RelationshipParticipant(Cardinality.MANY, productEntity, Participation.PARTIAL);
        RelationshipType rel = relationshipService.createRelationship("UserProductRel", List.of(p1, p2));

        // 2. User 엔티티 기준 삭제 호출
        relationshipService.deleteRelationshipByEntity(userEntity.getId());

        // 3. 검증: User와 연결된 관계가 삭제되었는지 확인
        assertThat(relationshipRepository.findById(rel.getId())).isEmpty();
    }

}
