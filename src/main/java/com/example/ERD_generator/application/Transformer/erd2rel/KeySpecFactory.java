package com.example.ERD_generator.application.Transformer.erd2rel;

import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationMappingType;
import com.example.ERD_generator.application.Transformer.erd2rel.model.KeyIdentifyingPolicy;
import com.example.ERD_generator.application.Transformer.erd2rel.model.KeySpec;
import com.example.ERD_generator.application.Transformer.erd2rel.model.KeySpecConstraint;
import com.example.ERD_generator.application.Transformer.erd2rel.model.KeySpecRequest;
import com.example.ERD_generator.common.type.Participation;
import java.util.List;

public class KeySpecFactory {

    public static KeySpec createForRelationshipType(KeySpecRequest keySpecRequest) {
        Participation parti = keySpecRequest.subordinateparti();

        KeyIdentifyingPolicy policy;
        KeySpecConstraint constraint;

        switch (keySpecRequest.mappingType()) {
            case ONE_TO_ONE -> {
                constraint = new KeySpecConstraint(parti == Participation.TOTAL, true);
                policy = KeyIdentifyingPolicy.NON_IDENTIFY_INDEPENDENT;
            }
            case ONE_TO_MANY -> {
                constraint = new KeySpecConstraint(parti == Participation.TOTAL, false);
                policy = KeyIdentifyingPolicy.NON_IDENTIFY_INDEPENDENT;
            }
            case MANY_TO_MANY, N_ARY -> {
                constraint = new KeySpecConstraint(true, false);
                policy = KeyIdentifyingPolicy.NON_IDENTIFY_COMPOSITE;
            }
            default -> throw new IllegalArgumentException("Invalid mapping type: " + keySpecRequest.mappingType());
        }

        if (keySpecRequest.keyIdentifyingPolicy() != null) {
            policy = keySpecRequest.keyIdentifyingPolicy();
        }

        return new KeySpec(
                keySpecRequest.dominantTableNames(),
                keySpecRequest.subordinateTableName(),
                keySpecRequest.mappingType(),
                policy,
                constraint,
                List.of(),
                keySpecRequest.relationshipName(),
                keySpecRequest.junctionKeyLayout()
        );
    }

    public static KeySpec createForMultiAttribute(String ownerName, String subordinateName) {
        return createForMultiAttribute(ownerName, subordinateName, null);
    }

    public static KeySpec createForMultiAttribute(String ownerName, String subordinateName, String valueColumnName) {

        /*
            다중값 속성의 의미를 담기 위해서는 일반 컬럼과 fk를 복합 키로 묶어야 한다.
         */
        List<String> subordinatePrimaryKeyColumnNames = valueColumnName == null
                ? List.of()
                : List.of(valueColumnName);

        return new KeySpec(
                List.of(ownerName),
                subordinateName,
                RelationMappingType.ONE_TO_MANY,
                KeyIdentifyingPolicy.NON_IDENTIFY_COMPOSITE,
                new KeySpecConstraint(true, false),
                subordinatePrimaryKeyColumnNames
        );
    }
}
