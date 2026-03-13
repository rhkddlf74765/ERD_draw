package com.example.ERD_generator.application.Transformer.erd2rel;

import java.util.List;

public record KeySpec(
        // PK 테이블
        List<String> dominantTableName,
        // FK 테이블
        String subordinateTableName,
        // Default는 IDENTIFY
        KeyIdentifyingPolicy keyIdentifyingPolicy,
        // fk가 갖게되는 제약조건
        KeySpecConstraint keySpecConstraint
) {

    public KeySpec(List<String> dominantTableName, String subordinateTableName, KeySpecConstraint keySpecConstraint) {
        this(dominantTableName, subordinateTableName, KeyIdentifyingPolicy.IDENTIFY, keySpecConstraint);
    }

    public KeySpec {

        if (keyIdentifyingPolicy == null) {
            keyIdentifyingPolicy = KeyIdentifyingPolicy.IDENTIFY;
        }
    }
}
