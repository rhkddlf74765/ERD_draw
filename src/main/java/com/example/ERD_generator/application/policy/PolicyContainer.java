package com.example.ERD_generator.application.policy;

import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationMappingType;
import com.example.ERD_generator.application.Transformer.erd2rel.KeyIdentifyingPolicy;

import java.util.HashMap;
import java.util.Map;

/**
 * 사용자가 설정한 여러 정책을 모두 담은 바구니
 * <p>
 * 특정 관계 ID를 넣었을 때 사용자가 설정한 정책이 있는지 확인하고,
 * <p>
 *  없으면 기본 정책을 반환한다.
 */
public class PolicyContainer {

    private final DefaultMappingPolicy defaults;
    private final Map<Long, RelationMappingPolicy> overridePolicies = new HashMap<>();

    public PolicyContainer(DefaultMappingPolicy defaults) {
        this.defaults = defaults;
    }

    /**
     * Policy Update
     * @param policy
     */
    public void setRelationPolicy(RelationMappingPolicy policy) {
        overridePolicies.put(policy.targetRelationId(), policy);
    }

    /**
     * Policy Deletion
     * @param relationId
     */
    public void removeRelationPolicy(Long relationId) {
        overridePolicies.remove(relationId);
    }

    /**
     * Policy 조회
     * <p> 사용자가 직접 설정한 policy가 있는지 확인한다.
     * <p> 직접 설정한 policy가 없으면 매핑 타입에 맞는 default policy 반환
     * @param relationId
     * @param mappingType
     * @return
     */
    public KeyIdentifyingPolicy getKeyIdentifyingPolicy(Long relationId, RelationMappingType mappingType) {
        if (overridePolicies.containsKey(relationId)) {
            return overridePolicies.get(relationId).customIdentifyingPolicy();
        }

        return defaults.getFor(mappingType);
    }


}
