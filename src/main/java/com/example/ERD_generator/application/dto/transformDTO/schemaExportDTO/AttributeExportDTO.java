package com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO;

import com.example.ERD_generator.application.dto.classifier.Action;
import com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.constraintDTO.ConstraintExportDTO;
import com.example.ERD_generator.common.type.AttributeType;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class AttributeExportDTO extends SchemaExportDTO {
    private String name;
    private AttributeType type;
    private UUID entityId;
    private List<ConstraintExportDTO> constraints = new ArrayList<>();

    public AttributeExportDTO(Action action, UUID id, String name, AttributeType type, UUID entityId) {
        super(action, id);
        this.name = name;
        this.type = type;
        this.entityId = entityId;
    }
    public void addConstraint(ConstraintExportDTO constraint) {
        if (constraints == null) {
            constraints = new ArrayList<>();
        }
        constraints.add(constraint);
    }

    public void deleteConstraint(ConstraintExportDTO constraint) {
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

    public List<ConstraintExportDTO> getConstraints() {
        return constraints;
    }
}
