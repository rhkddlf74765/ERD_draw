package application.dto.transformSourceDTO.relationalSourceDTO;

import application.dto.classifier.Action;
import application.dto.transformSourceDTO.relationalSourceDTO.constraintDTO.ConstraintDTO;
import common.type.AttributeType;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class AttributeSourceDTO extends RelationalSourceDTO {
    private String name;
    private AttributeType type;
    private UUID entityId;
    private List<ConstraintDTO> constraints = new ArrayList<>();

    public AttributeSourceDTO(Action action, UUID id, String name, AttributeType type, UUID entityId) {
        super(action, id);
        this.name = name;
        this.type = type;
        this.entityId = entityId;
    }
    public void addConstraint(ConstraintDTO constraint) {
        if (constraints == null) {
            constraints = new ArrayList<>();
        }
        constraints.add(constraint);
    }

    public void deleteConstraint(ConstraintDTO constraint) {
        constraints.remove(constraint);
        if (constraints.size() == 0) {
            constraints = null;
        }
    }

    public String getName() {
        return name;
    }

    public AttributeType getType() {
        return type;
    }

    public UUID getEntityId() {
        return entityId;
    }

    public List<ConstraintDTO> getConstraints() {
        return constraints;
    }
}
