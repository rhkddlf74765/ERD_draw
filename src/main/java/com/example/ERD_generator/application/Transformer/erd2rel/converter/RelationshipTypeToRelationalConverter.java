package com.example.ERD_generator.application.Transformer.erd2rel.converter;

import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipParticipant;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.application.Transformer.erd2rel.KeySpecFactory;
import com.example.ERD_generator.application.Transformer.erd2rel.model.RelationalMappingBlueprint;
import com.example.ERD_generator.application.Transformer.erd2rel.model.AttributeConversionInput;
import com.example.ERD_generator.application.Transformer.erd2rel.model.JunctionKeyLayout;
import com.example.ERD_generator.application.Transformer.erd2rel.model.KeySpecRequest;
import com.example.ERD_generator.application.Transformer.erd2rel.model.MappingRequest;
import com.example.ERD_generator.application.Transformer.erd2rel.model.SchemaTableSpec;
import com.example.ERD_generator.application.policy.DefaultMappingPolicy;
import com.example.ERD_generator.common.type.Participation;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class RelationshipTypeToRelationalConverter implements RelationalConverter<MappingRequest<RelationshipType>, RelationalMappingBlueprint> {

    private final AttributeToRelationalConverter attributeToRelationalConverter;

    /**
     * {@link RelationshipType}을 Relational model로 매핑하기 위한 작업을 수행한다.
     * @param request
     * @return
     */
    @Override
    public RelationalMappingBlueprint convert(MappingRequest<RelationshipType> request) {

        RelationalMappingBlueprint result = new RelationalMappingBlueprint(request.workspaceId());
        fill(request, result);
        return result;
    }

    @Override
    public void fill(MappingRequest<RelationshipType> request,  RelationalMappingBlueprint result) {
        RelationshipType source = request.source();
        Long workspaceId = request.workspaceId();

        // Dominant 이름 추출
        List<RelationshipParticipant> dominants = source.getDominants();
        List<String> dominantNames = dominants.stream()
                .map(d -> d.getEntity().getName())
                .toList();

        // Subordinate 추출
        RelationshipParticipant subordinate = source.getSubordinate();
        String subordinateName;
        Participation subordinateParticipation;
        // 엔티티 테이블로 옮겨지는 관계 속성은 관계 이름을 붙여 엔티티 자신의 컬럼, 다른 관계의 속성과 구분한다
        String attributeColumnPrefix;
        // 연결 테이블의 PK·UNIQUE는 dominant의 카디널리티로 정한다. dominantNames와 같은 목록에서 읽어 위치가 맞는다
        JunctionKeyLayout junctionKeyLayout;

        if (source.getMappingType().isNeedsJuctionTable()) {
            // junction table 생성을 위한 tableSpec 추가
            String junctionName = source.getName();
            result.addTableSpec(new SchemaTableSpec(junctionName, SchemaTableSpec.TableOrigin.JUNCTION));
            subordinateName = junctionName;
            subordinateParticipation = Participation.TOTAL;
            attributeColumnPrefix = null;
            junctionKeyLayout = JunctionKeyLayout.fromCardinalities(
                    dominants.stream().map(RelationshipParticipant::getCardinality).toList()
            );
        }
        else {
            subordinateName = subordinate.getEntity().getName();
            subordinateParticipation = subordinate.getParticipation();
            attributeColumnPrefix = source.getName();
            junctionKeyLayout = null;
        }

        // Attribute 명세 생성
        // 생성된 column들은 subordinate 테이블에 추가된다.
        source.getAttributes().forEach(a -> {
            attributeToRelationalConverter.fill(
                    new AttributeConversionInput(subordinateName, a, workspaceId, attributeColumnPrefix),
                    result
            );
        });

        // 관계 매핑 명세 생성
        KeySpecRequest keySpecRequest = KeySpecRequest.builder()
                .mappingType(source.getMappingType())
                .dominantTableNames(dominantNames)
                .subordinateTableName(subordinateName)
                .subordinateparti(subordinateParticipation)
                .keyIdentifyingPolicy(DefaultMappingPolicy.createStandard().getFor(source.getMappingType()))
                .relationshipName(source.getName())
                .junctionKeyLayout(junctionKeyLayout)
                .build();

        result.addKeySpec(KeySpecFactory.createForRelationshipType(keySpecRequest));
    }
}
