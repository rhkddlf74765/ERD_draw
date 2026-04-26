package com.example.ERD_generator.application.policy;

/**
 * 전체 정책의 보따리 역할
 * @param workspaceId
 */
public record MappingPolicyPackage(
    Long workspaceId,
    PolicyContainer policyContainer

    // fk naming policy 추가
) {
//    getPolicyFor(Long SchemaId) {
//
//    }
}
