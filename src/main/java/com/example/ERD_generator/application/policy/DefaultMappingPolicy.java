package com.example.ERD_generator.application.policy;

import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationMappingType;
import com.example.ERD_generator.application.Transformer.erd2rel.model.KeyIdentifyingPolicy;

/**
 * 관계 종류별 기본 매핑 정책을 저장한 값 객체
 * @param oneToOneDefault
 * @param oneToManyDefault
 * @param manyToManyDefault
 * @param nAryDefault
 */
public record DefaultMappingPolicy(
        KeyIdentifyingPolicy oneToOneDefault,
        KeyIdentifyingPolicy oneToManyDefault,
        KeyIdentifyingPolicy manyToManyDefault,
        KeyIdentifyingPolicy nAryDefault
) {
    public KeyIdentifyingPolicy getFor(RelationMappingType mappingType) {
        return switch (mappingType) {
            case ONE_TO_ONE -> oneToOneDefault;
            case ONE_TO_MANY -> oneToManyDefault;
            case MANY_TO_MANY -> manyToManyDefault;
            case N_ARY -> nAryDefault;
        };
    }

    public static DefaultMappingPolicy createStandard() {
        return new DefaultMappingPolicy(
                KeyIdentifyingPolicy.NON_IDENTIFY_INDEPENDENT,
                KeyIdentifyingPolicy.NON_IDENTIFY_INDEPENDENT,
                KeyIdentifyingPolicy.NON_IDENTIFY_COMPOSITE,
                KeyIdentifyingPolicy.NON_IDENTIFY_COMPOSITE
        );
    }

}
