package com.example.ERD_generator.application.Transformer.erd2rel;

import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationMappingType;
import com.example.ERD_generator.common.type.Cardinality;
import com.example.ERD_generator.common.type.Participation;

import java.util.List;

/**
 * ERD -> Relational Model로의 관계 매핑에서 생성되는 FK의 제약 조건 및 전략 설정 로직 구현
 */
public class KeySpecFactory {

    public static KeySpec createForRelationshipType(KeySpecRequest keySpecRequest){

        Participation parti = keySpecRequest.subordinateparti();

        KeySpecConstraint constraint = switch (keySpecRequest.mappingType()) {

            case ONE_TO_ONE ->
                    new KeySpecConstraint(parti == Participation.TOTAL, true);

            case ONE_TO_MANY ->
                    new KeySpecConstraint(parti == Participation.TOTAL, false);

            case MANY_TO_MANY, N_ARY ->
                    new KeySpecConstraint(true, false); // 교차 테이블은 보통 필수+중복허용
        };

        return new KeySpec(
                keySpecRequest.dominanteTableNames(),
                keySpecRequest.subordinateTableName(),
                keySpecRequest.keyIdentifyingPolicy(),
                constraint
        );

    }

    public static KeySpec createForMultiAttribute(String ownerName, String subordinateName) {

        // MultiAttribute의 keyIdentifyingPolicy는 NON_IDENTIFYING_COMPOSITE로 거의 고정

        return new KeySpec(
                List.of(ownerName),
                subordinateName,
                KeyIdentifyingPolicy.NON_IDENTIFY_COMPOSITE,
                new KeySpecConstraint(true,true)
        );
    }
}
