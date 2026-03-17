package com.example.ERD_generator.application.Transformer.erd2rel;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.application.converter.BaseConverter;
import com.example.ERD_generator.application.converter.PolicyInformedConverter;
import com.example.ERD_generator.application.converter.SchemaElementConverter;
import com.example.ERD_generator.application.policy.MappingPolicyPackage;
import lombok.RequiredArgsConstructor;

import javax.swing.text.html.parser.Entity;

@RequiredArgsConstructor
public class RelationalMappingSpecifier implements PolicyInformedConverter<MappingRequest<SchemaElement>, RelationalMappingBlueprint, MappingPolicyPackage> {

    private EntityTypeToRelationalConverter entityTypeToRelationalConverter;
    private RelationshipTypeToRelationalConverter relationshipTypeToRelationalConverter;

    /**
     * {@link SchemaElement}를 Relational Model 매핑을 위한 객체로 변환하여 {@link RelationalMappingBlueprint}에 저장한다.
     * <p><주의 사항></p>
     * <li>단독 {@linkplain  "Attribute"}는 변환 불가능
     * @param request {@link SchemaElement}의 래퍼 레코드 {@link MappingRequest}로 내부에 UserId가 저장되어 있음
     * @return {@link RelationalMappingBlueprint} 객체
     */
    @Override
    public RelationalMappingBlueprint convert(MappingRequest<SchemaElement> request, MappingPolicyPackage userPolicy) {

        SchemaElement source = request.source();
        Long userId = request.userId();

        if (userId != source.getUserId()) {
            throw new IllegalArgumentException("userId should be equal to Object's userId");
        }

        RelationalMappingBlueprint mappingResult = new RelationalMappingBlueprint(userId);

        if (source instanceof EntityType e) {

            MappingRequest<EntityType> childRequest = new MappingRequest<>(e, userId);
            mappingResult.addAll(entityTypeToRelationalConverter.convert(childRequest, userPolicy));
        }
        else if (source instanceof RelationshipType r) {
            MappingRequest<RelationshipType> childRequest = new MappingRequest<>(r, userId);
            mappingResult.addAll(relationshipTypeToRelationalConverter.convert(childRequest, userPolicy));
        }
        else
            throw new IllegalArgumentException("Unsupported source type: " + source.getClass());
        return mappingResult;
    }
}
