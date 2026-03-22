package com.example.ERD_generator.application.policy;

import com.example.ERD_generator.common.type.ConstraintType;
import lombok.Getter;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Getter
public class GroupingPolicy {

    /**
     * 어떤 속성들을 묶을 것인가?는 개별 속성 혼자서 결정할 수 없다.
     * <p>묶음은 엔티티(테이블) 레벨의 제약조건을 만들기 위한 행위이기 때문에 EntityType 객체의 ID를 가리키도록 한다.
     */
    private final Long targetEntityTypeId;

    /**
     * Map<제약 타입, Map<컬럼명, 그룹 ID>>
     */
    private final Map<ConstraintType, Map<String, String>> groupsByType = new HashMap<>();

    public GroupingPolicy(Long targetEntityTypeId) {
        this.targetEntityTypeId = targetEntityTypeId;
    }

    public void bindColumns(ConstraintType type, String groupId, String... columnNames) {
        groupsByType.computeIfAbsent(type, k -> new HashMap<>());
        for (String name : columnNames) {
            groupsByType.get(type).put(name, groupId);
        }
    }

    public String getGroupId(ConstraintType type, String columnName) {
        return Optional.ofNullable(groupsByType.get(type))
                .map(mapp -> mapp.get(columnName))
                .orElse(columnName);
    }

}
