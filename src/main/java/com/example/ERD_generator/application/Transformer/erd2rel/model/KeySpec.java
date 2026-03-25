package com.example.ERD_generator.application.Transformer.erd2rel.model;

import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationMappingType;

import java.util.List;

public record KeySpec(
        // PK 테이블
        List<String> dominantTableName,
        // FK 테이블
        String subordinateTableName,
        // 매핑 타입 기록
        // linker에서 매핑 타입에 따라 다른 제약 조건 부여 전략을 사용함
        RelationMappingType mappingType,
        // Default는 IDENTIFY
        KeyIdentifyingPolicy keyIdentifyingPolicy,
        // fk가 갖게되는 제약조건
        KeySpecConstraint keySpecConstraint
) {

    public KeySpec(List<String> dominantTableName, String subordinateTableName, RelationMappingType mappingType, KeySpecConstraint keySpecConstraint) {
        this(dominantTableName, subordinateTableName, mappingType, KeyIdentifyingPolicy.IDENTIFY, keySpecConstraint);
    }

    public KeySpec {

        if (keyIdentifyingPolicy == null) {
            keyIdentifyingPolicy = KeyIdentifyingPolicy.IDENTIFY;
        }
    }
}
