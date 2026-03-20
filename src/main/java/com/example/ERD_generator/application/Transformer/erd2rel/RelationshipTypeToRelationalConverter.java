package com.example.ERD_generator.application.Transformer.erd2rel;

import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipParticipant;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.application.converter.PolicyInformedConverter;
import com.example.ERD_generator.application.policy.PolicyContainer;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class RelationshipTypeToRelationalConverter implements PolicyInformedConverter<MappingRequest<RelationshipType>, RelationalMappingBlueprint, PolicyContainer> {

    private final AttributeToRelationalConverter attributeToRelationalConverter;

    /**
     * {@link RelationshipType}을 Relational model로 매핑하기 위한 작업을 수행한다.
     * @param request
     * @return
     */
    @Override
    public RelationalMappingBlueprint convert(MappingRequest<RelationshipType> request, PolicyContainer policyContainer) {

        RelationalMappingBlueprint result = new RelationalMappingBlueprint(request.userId());
        fill(request, policyContainer, result);
        return result;
    }

    @Override
    public void fill(MappingRequest<RelationshipType> request, PolicyContainer policyContainer, RelationalMappingBlueprint result) {
        RelationshipType source = request.source();
        Long userId = request.userId();

        // Dominant 이름 추출
        List<String> dominantNames = source.getDominants().stream()
                .map(d -> d.getEntity().getName())
                .toList();

        // Subordinate 추출
        RelationshipParticipant subordinate = source.getSubordinate();
        String targetTableName;

        if (source.getMappingType().isNeedsJuctionTable()) {
            String junctionName = source.getName();
            result.addTableSpec(new SchemaTableSpec(junctionName, SchemaTableSpec.TableOrigin.JUNCTION));
            targetTableName = junctionName;
        }
        else {
            targetTableName = subordinate.getEntity().getName();
        }

        // Attribute 명세 생성
        source.getAttributes().forEach(a -> {
            attributeToRelationalConverter.fill(new AttributeConversionInput(targetTableName, a, userId), policyContainer, result);
        });

        // 사용자 정책 반환
        // 사용자가 설정하지 않았을 경우 매핑 타입에 따른 디폴트 정책 반환
        KeyIdentifyingPolicy policy = policyContainer.getKeyIdentifyingPolicy(source.getId(), source.getMappingType());

        // 관계 매핑 명세 생성
        KeySpecRequest keySpecRequest = KeySpecRequest.builder()
                .mappingType(source.getMappingType())
                .dominanteTableNames(dominantNames)
                .subordinateTableName(targetTableName)
                .subordinateparti(subordinate.getParticipation())
                .keyIdentifyingPolicy(policy)
                .build();

        result.addKeySpec(KeySpecFactory.createForRelationshipType(keySpecRequest));
    }
}
