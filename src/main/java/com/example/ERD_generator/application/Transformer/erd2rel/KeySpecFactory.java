package com.example.ERD_generator.application.Transformer.erd2rel;

import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationMappingType;
import com.example.ERD_generator.application.Transformer.erd2rel.model.KeyIdentifyingPolicy;
import com.example.ERD_generator.application.Transformer.erd2rel.model.KeySpec;
import com.example.ERD_generator.application.Transformer.erd2rel.model.KeySpecConstraint;
import com.example.ERD_generator.application.Transformer.erd2rel.model.KeySpecRequest;
import com.example.ERD_generator.common.type.Participation;

import java.util.List;

/**
 * ERD -> Relational Model로의 관계 매핑에서 생성되는 FK의 제약 조건 및 전략 설정 로직 구현
 */
public class KeySpecFactory {

    public static KeySpec createForRelationshipType(KeySpecRequest keySpecRequest){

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
            } // 교차 테이블은 보통 필수+중복허용
            default -> {
                throw new IllegalArgumentException("Invalid mapping type: " + keySpecRequest.mappingType());
            }
        };

        // Custom Policy를 최우선으로 적용한다.
        if (keySpecRequest.keyIdentifyingPolicy() != null) {
            policy = keySpecRequest.keyIdentifyingPolicy();
        }

        return new KeySpec(
                keySpecRequest.dominantTableNames(),
                keySpecRequest.subordinateTableName(),
                keySpecRequest.mappingType(),
                policy,
                constraint
        );

    }

    public static KeySpec createForMultiAttribute(String ownerName, String subordinateName) {

        // MultiAttribute의 keyIdentifyingPolicy는 NON_IDENTIFYING_COMPOSITE로 거의 고정

        return new KeySpec(
                List.of(ownerName),
                subordinateName,
                RelationMappingType.ONE_TO_MANY,
                KeyIdentifyingPolicy.NON_IDENTIFY_COMPOSITE,
                new KeySpecConstraint(true,true)
        );
    }
}
