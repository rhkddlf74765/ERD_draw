package com.example.ERD_generator.application.Transformer.erd2rel;

import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationMappingType;
import com.example.ERD_generator.common.type.Participation;
import lombok.Builder;

import java.util.List;

@Builder
public record KeySpecRequest(
        RelationMappingType mappingType,
        List<String> dominanteTableNames,
        String subordinateTableName,
        Participation subordinateparti,
        KeyIdentifyingPolicy keyIdentifyingPolicy
) {
}
