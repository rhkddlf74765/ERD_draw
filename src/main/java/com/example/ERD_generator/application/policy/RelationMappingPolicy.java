package com.example.ERD_generator.application.policy;

import com.example.ERD_generator.application.Transformer.erd2rel.model.KeyIdentifyingPolicy;

import java.util.Optional;

/**
 * Relational model로의 매핑을 위해 사용자가 지정한 custom policy
 * <p>
 *     개별 관계 하나하나에 대한 세부 설정
 * </p>
 * @param targetRelationId
 * @param customIdentifyingPolicy
 * @param forceJunction
 * @param customTableName
 * @param customFKName
 */
public record RelationMappingPolicy(

        Long targetRelationId,
        KeyIdentifyingPolicy customIdentifyingPolicy,
        boolean forceJunction,
        Optional<String> customTableName,
        Optional<String> customFKName
) {

}
