package com.example.ERD_generator.application.Transformer.erd2rel;

import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipParticipant;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.application.converter.BaseConverter;
import com.example.ERD_generator.application.converter.PolicyInformedConverter;
import com.example.ERD_generator.application.converter.SchemaElementConverter;
import com.example.ERD_generator.application.policy.MappingPolicyPackage;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@RequiredArgsConstructor
public class RelationshipTypeToRelationalConverter implements PolicyInformedConverter<MappingRequest<RelationshipType>, RelationalMappingBlueprint, MappingPolicyPackage> {

    private final AttributeToRelationalConverter attributeToRelationalConverter;

    /**
     * {@link RelationshipType}을 Relational model로 매핑하기 위한 작업을 수행한다.
     * @param request
     * @return
     */
    @Override
    public RelationalMappingBlueprint convert(MappingRequest<RelationshipType> request, MappingPolicyPackage userPolicy) {

        Long userId = request.userId();
        RelationshipType source = request.source();

        RelationalMappingBlueprint result = new RelationalMappingBlueprint(userId);

        // get dominants
        List<RelationshipParticipant> dominants = source.getDominants();

        List<String> dominantNames = new ArrayList<>();
        dominants.forEach(dominant -> {dominantNames.add(dominant.getEntity().getName());});

        // get subordinate name
        RelationshipParticipant subordinate = source.getSubordinate();

        String subordinateName;

        // create junction table if Rel has M : N or N_Ary mappingType
        if (source.getMappingType().isNeedsJuctionTable()) {

            // add junction table spec into SchemaTableSpec
            SchemaTableSpec junction = new SchemaTableSpec(source.getName(), SchemaTableSpec.TableOrigin.JUNCTION);
            result.addTableSpec(junction);

            subordinateName = junction.tableName();
        }
        else {
            subordinateName = subordinate.getEntity().getName();
        }

        final String finalSubordinateName = subordinateName;

        // handle Attribute
        source.getAttributes().forEach(a -> {
            AttributeConversionInput context = new AttributeConversionInput(finalSubordinateName, a, userId);
            result.addAll(attributeToRelationalConverter.convert(context, userPolicy));
        });

        // handle Relationship Mapping

        KeySpecRequest keySpecRequest = KeySpecRequest.builder()
                                            .mappingType(source.getMappingType())
                                            .dominanteTableNames(dominantNames)
                                            .subordinateTableName(subordinateName)
                                            .subordinateparti(subordinate.getParticipation())
                                            .keyIdentifyingPolicy(userPolicy.getPolicyFor(source.getId()))
                                            .build();

        KeySpec keySpec = KeySpecFactory.createForRelationshipType(keySpecRequest);
        result.addKeySpec(keySpec);

        return result;
    }
}
