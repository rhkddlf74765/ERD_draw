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
        List<String> subordinatePrimaryKeyColumnNames,
        /*
            이 명세를 만든 관계의 이름. 관계가 아닌 명세(다중값 속성)는 null이다.
            관계 FK의 컬럼 이름을 다른 관계·반복 참여와 구분하는 데 쓴다.
         */
        String relationshipName,
        /*
            연결 테이블(M:N, N항)의 PK·UNIQUE 구성. null이면 모든 FK가 PK가 된다.
         */
        JunctionKeyLayout junctionKeyLayout
) {

    public KeySpec(
            List<String> dominantTableName,
            String subordinateTableName,
            RelationMappingType mappingType,
            KeySpecConstraint keySpecConstraint
    ) {
        this(dominantTableName, subordinateTableName, mappingType, KeyIdentifyingPolicy.IDENTIFY, keySpecConstraint, List.of(), null, null);
    }

    public KeySpec(
            List<String> dominantTableName,
            String subordinateTableName,
            RelationMappingType mappingType,
            KeyIdentifyingPolicy keyIdentifyingPolicy,
            KeySpecConstraint keySpecConstraint
    ) {
        this(dominantTableName, subordinateTableName, mappingType, keyIdentifyingPolicy, keySpecConstraint, List.of(), null, null);
    }

    /**
     * 관계가 아닌 명세를 만든다. FK 이름은 {@code 참조테이블.PK}로 정해진다.
     *
     * @param dominantTableName 참조할 테이블 이름
     * @param subordinateTableName FK를 받을 테이블 이름
     * @param mappingType 매핑 타입
     * @param keyIdentifyingPolicy 식별 정책
     * @param keySpecConstraint FK 컬럼 제약
     * @param subordinatePrimaryKeyColumnNames FK와 함께 PK로 묶을 컬럼 이름
     */
    public KeySpec(
            List<String> dominantTableName,
            String subordinateTableName,
            RelationMappingType mappingType,
            KeyIdentifyingPolicy keyIdentifyingPolicy,
            KeySpecConstraint keySpecConstraint,
            List<String> subordinatePrimaryKeyColumnNames
    ) {
        this(dominantTableName, subordinateTableName, mappingType, keyIdentifyingPolicy, keySpecConstraint,
                subordinatePrimaryKeyColumnNames, null, null);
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
