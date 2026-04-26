package com.example.ERD_generator.application.Transformer.erd2rel;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationMappingType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipParticipant;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.Domain.attribute.MultiAttribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.SingleAttribute;
import com.example.ERD_generator.application.Transformer.erd2rel.converter.AttributeToRelationalConverter;
import com.example.ERD_generator.application.Transformer.erd2rel.converter.EntityTypeToRelationalConverter;
import com.example.ERD_generator.application.Transformer.erd2rel.converter.RelationshipTypeToRelationalConverter;
import com.example.ERD_generator.application.Transformer.erd2rel.model.KeyIdentifyingPolicy;
import com.example.ERD_generator.application.Transformer.erd2rel.model.MappingRequest;
import com.example.ERD_generator.application.Transformer.erd2rel.model.RelationalMappingBlueprint;
import com.example.ERD_generator.application.Transformer.erd2rel.pipeline.RelationalMappingSpecifier;
import com.example.ERD_generator.application.policy.DefaultMappingPolicy;
import com.example.ERD_generator.application.policy.MappingPolicyPackage;
import com.example.ERD_generator.application.policy.PolicyContainer;
import com.example.ERD_generator.application.policy.RelationMappingPolicy;
import com.example.ERD_generator.common.type.AttributeType;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.example.ERD_generator.common.type.Participation;
import org.junit.jupiter.api.*;
import org.mockito.Mockito;

import java.util.List;
import java.util.Optional;

@TestMethodOrder(MethodOrderer.Random.class)
public class RelationalMappingTest {

    private RelationalMappingSpecifier specifier;
    private EntityTypeToRelationalConverter entityConverter;
    private AttributeToRelationalConverter attributeConverter;
    private RelationshipTypeToRelationalConverter relationshipConverter;

    private PolicyContainer policyContainer;
    private final Long userId = 1L;

    @BeforeEach
    void setUp() {
        attributeConverter = new AttributeToRelationalConverter();
        entityConverter = new EntityTypeToRelationalConverter(attributeConverter);
        relationshipConverter = new RelationshipTypeToRelationalConverter(attributeConverter);
        specifier = new RelationalMappingSpecifier(entityConverter, relationshipConverter);

        policyContainer = new PolicyContainer(DefaultMappingPolicy.createStandard());
    }

    @Test
    @DisplayName("엔티티와 단일 속성 변환 테스트: 테이블 1개와 속성 1개 생성")
    void testEntityWithSingleAttribute() {
        EntityType entity = new EntityType("User", userId);
        entity.addAttribute(new SingleAttribute("email", userId, AttributeType.INT));

        MappingPolicyPackage policyPackage = new MappingPolicyPackage(userId, policyContainer);
        MappingRequest<SchemaElement> request = new MappingRequest<>(entity, userId);

        RelationalMappingBlueprint blueprint = specifier.convert(request);

        assertThat(blueprint.getTableSpecs()).hasSize(1);
        assertThat(blueprint.getTableSpecs().get(0).tableName()).isEqualTo("User");
        assertThat(blueprint.getColumnSpecs()).hasSize(1);
        assertThat(blueprint.getColumnSpecs().get(0).column().getName()).isEqualTo("email");
    }

    @Test
    @DisplayName("Multi-Attribute 변환 테스트: 교차 테이블 생성 검증")
    void testMultiAttributeMapping() {
        EntityType entity = new EntityType("Member", userId);
        entity.addAttribute(new MultiAttribute("hobbies", userId,AttributeType.FLOAT));

        MappingPolicyPackage policyPackage = new MappingPolicyPackage(userId, policyContainer);
        MappingRequest<SchemaElement> request = new MappingRequest<>(entity, userId);

        RelationalMappingBlueprint blueprint = specifier.convert(request);
        assertThat(blueprint.getTableSpecs()).hasSize(2);
        assertThat(blueprint.getTableSpecs().stream()
                .anyMatch(t -> t.tableName().equals("Member_hobbies"))).isTrue();

        assertThat(blueprint.getColumnSpecs().stream()
                .filter(c -> c.column().getName().equals("hobbies"))
                .findFirst()
                .get().ownerTableName()).isEqualTo("Member_hobbies");
    }

    @Test
    @DisplayName("요청자 ID와 객체 소유자 ID가 다르면 예외가 발생해야 함")
    void testSecurityCheck() {
        EntityType entity = new EntityType("Member", 999L);
        MappingPolicyPackage policyPackage = new MappingPolicyPackage(userId, policyContainer);

        assertThrows(IllegalArgumentException.class, () -> {
            MappingRequest<SchemaElement> request = new MappingRequest<>(entity, userId);
            specifier.convert(request);});
    }

    @Test
    @DisplayName("관계 정책 적용 테스트 : 사용자 설정에 따라 정책이 바뀌어야 한다.")
    void testRelationshipPolicyOverride() {

        EntityType owner = new EntityType("Owner", userId);
        EntityType car = new EntityType("Car", userId);

        RelationshipType rel = Mockito.mock(RelationshipType.class);
        Mockito.when(rel.getId()).thenReturn(100L);
        Mockito.when(rel.getWorkspaceId()).thenReturn(userId);

        // dominant 설정
        RelationshipParticipant dominant = Mockito.mock(RelationshipParticipant.class);
        Mockito.when(dominant.getEntity()).thenReturn(owner);
        Mockito.when(rel.getDominants()).thenReturn(List.of(dominant));

        // subordinate 설정
        RelationshipParticipant subordinate = Mockito.mock(RelationshipParticipant.class);
        Mockito.when(subordinate.getEntity()).thenReturn(car);
        Mockito.when(rel.getSubordinate()).thenReturn(subordinate);

        // participation 및 mapping type 설정
        Mockito.when(subordinate.getParticipation()).thenReturn(Participation.TOTAL);
        Mockito.when(rel.getMappingType()).thenReturn(RelationMappingType.ONE_TO_MANY);

        // attribute 설정
        Mockito.when(rel.getAttributes()).thenReturn(List.of());

        // 사용자 입력 커스텀 정책 설정
        policyContainer.setRelationPolicy(new RelationMappingPolicy(100L, KeyIdentifyingPolicy.IDENTIFY, false,
                Optional.empty(), Optional.empty()));

        MappingPolicyPackage policyPackage = new MappingPolicyPackage(userId, policyContainer);
        MappingRequest<SchemaElement> request = new MappingRequest<>(rel, userId);

        // specifier 실행
        RelationalMappingBlueprint blueprint = specifier.convert(request);

        assertThat(blueprint.getKeySpec().get(0).keyIdentifyingPolicy()).isEqualTo(KeyIdentifyingPolicy.NON_IDENTIFY_INDEPENDENT);
        assertThat(blueprint.getKeySpec().get(0).subordinateTableName()).isEqualTo("Car");
    }
}
