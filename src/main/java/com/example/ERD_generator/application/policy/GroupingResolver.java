package com.example.ERD_generator.application.policy;

import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.common.type.ConstraintType;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class GroupingResolver {

    public Map<String, List<Attribute>> resolveGroups(Long entityId, List<Attribute> attributes, ConstraintType type, GroupingPolicy policy) {
        return attributes.stream()
                .filter(attr -> attr.hasConstraint(type))
                .collect(Collectors.groupingBy(attr -> policy.getGroupId(type, attr.getName())));
    }

}
