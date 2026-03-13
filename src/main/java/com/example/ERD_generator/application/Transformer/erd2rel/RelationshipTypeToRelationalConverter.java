package com.example.ERD_generator.application.Transformer.erd2rel;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipParticipant;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.application.converter.SchemaElementConverter;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@RequiredArgsConstructor
public class RelationshipTypeToRelationalConverter implements SchemaElementConverter<RelationshipType, RelationalDraft> {

    private final AttributeToRelationalConverter attributeToRelationalConverter;

    /**
     * {@link RelationshipType}을 Relational model로 매핑하기 위한 작업을 수행한다.
     * @param source
     * @return
     */
    @Override
    public RelationalDraft convert(RelationshipType source) {

        RelationalDraft result = new RelationalDraft();

        // get dominants
        List<RelationshipParticipant> dominants = source.getDominants();

        List<String> dominantNames = new ArrayList<>();
        dominants.forEach(dominant -> {dominantNames.add(dominant.getEntity().getName());});

        // get subordinate name
        RelationshipParticipant subordinate = source.getSubordinate();
        String subordinateName = subordinate.getEntity().getName();

        // create junction table if Rel has M : N or N_Ary mappingType
        if (source.getMappingType().isNeedsJuctionTable()) {

            SchemaTable junctionTable = new SchemaTable(source.getName(), source.getUserId());
            result.addTable(junctionTable);

            subordinateName = junctionTable.getTableName();
        }

        final String finalSubordinateName = subordinateName;

        // handle Attribute
        source.getAttributes().forEach(a -> {
            AttributeConversionInput context = new AttributeConversionInput(finalSubordinateName, a);
            result.addAll(attributeToRelationalConverter.convert(context));
        });

        // handle Relationship Mapping

        KeySpecRequest keySpecRequest = KeySpecRequest.builder()
                                            .mappingType(source.getMappingType())
                                            .dominanteTableNames(dominantNames)
                                            .subordinateTableName(subordinateName)
                                            .subordinateparti(subordinate.getParticipation())
                                            .keyIdentifyingPolicy(PolicyContainer.getPolicyFor(source.getId()))
                                            .build();

        KeySpec keySpec = KeySpecFactory.createForRelationshipType(keySpecRequest);
        result.addKeySpec(keySpec);

        return result;
    }
}
