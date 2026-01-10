package application.dto;

import application.dto.classifier.Action;
import application.dto.classifier.Type;
import application.dto.constraintDTO.ConstraintDTO;
import common.type.AttributeType;

import java.util.List;

public class AttributeDTO implements CommandDTO {

    private final Action action;
    private final String entityName;
    private final String attributeName;
    private final AttributeType attributeType;
    private final List<ConstraintDTO> constraints;

    public AttributeDTO(
            String entityName,
            String attributeName,
            AttributeType attributeType,
            List<ConstraintDTO> constraints,
            Action action
    ) {
        this.entityName = entityName;
        this.attributeName = attributeName;
        this.attributeType = attributeType;
        this.constraints = List.copyOf(constraints);
        this.action = action;
    }

    public String getEntityName() {
        return entityName;
    }

    public String getAttributeName() {
        return attributeName;
    }

    public AttributeType getAttributeType() {
        return attributeType;
    }

    public List<ConstraintDTO> getConstraints() {
        return constraints;
    }

    @Override
    public Action getAction() {
        return action;
    }

    @Override
    public Type getType() {
        return Type.ATTRIBUTE;
    }
}
