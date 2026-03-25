package com.example.ERD_generator.application.policy;

import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.common.type.ConstraintType;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class GroupingResolver {

    /**
     * 속성 리스트를 받아, 정책에 따라 특정 제약조건으로 묶일 그룹들을 반환한다
     * @param entityId
     * @param attributes
     * @param type
     * @param policy
     * @return
     */
//    public Map<String, List<Attribute>> resolveGroups(Long entityId, List<Attribute> attributes, ConstraintType type, GroupingPolicy policy) {
//        return attributes.stream()
//                .filter(attr -> attr.hasConstraint(type))
//                .collect(Collectors.groupingBy(attr -> policy.getGroupId(type, attr.getName())));
//    }

}
