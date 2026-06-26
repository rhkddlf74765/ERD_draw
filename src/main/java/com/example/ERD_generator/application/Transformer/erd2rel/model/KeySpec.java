package com.example.ERD_generator.application.Transformer.erd2rel.model;

import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationMappingType;
import java.util.List;

public record KeySpec(
        List<String> dominantTableName,
        String subordinateTableName,
        RelationMappingType mappingType,
        KeyIdentifyingPolicy keyIdentifyingPolicy,
        KeySpecConstraint keySpecConstraint,
        /*
            FK 외에 subordinate 쪽에서 PK로 같이 묶어야 할 컬럼명
         */
        List<String> subordinatePrimaryKeyColumnNames
) {

    public KeySpec(
            List<String> dominantTableName,
            String subordinateTableName,
            RelationMappingType mappingType,
            KeySpecConstraint keySpecConstraint
    ) {
        this(dominantTableName, subordinateTableName, mappingType, KeyIdentifyingPolicy.IDENTIFY, keySpecConstraint, List.of());
    }

    public KeySpec(
            List<String> dominantTableName,
            String subordinateTableName,
            RelationMappingType mappingType,
            KeyIdentifyingPolicy keyIdentifyingPolicy,
            KeySpecConstraint keySpecConstraint
    ) {
        this(dominantTableName, subordinateTableName, mappingType, keyIdentifyingPolicy, keySpecConstraint, List.of());
    }

    public KeySpec {
        if (keyIdentifyingPolicy == null) {
            keyIdentifyingPolicy = KeyIdentifyingPolicy.IDENTIFY;
        }
        if (subordinatePrimaryKeyColumnNames == null) {
            subordinatePrimaryKeyColumnNames = List.of();
        } else {
            subordinatePrimaryKeyColumnNames = List.copyOf(subordinatePrimaryKeyColumnNames);
        }
    }
}
