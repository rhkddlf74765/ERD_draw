package com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO;

import com.example.ERD_generator.application.dto.requestDTO.classifier.Action;
import com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.constraintDTO.ConstraintExportDTO;
import com.example.ERD_generator.common.type.AttributeType;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Getter
public class AttributeExportDTO extends SchemaExportDTO {
    private final String name;
    private final AttributeType type;
    private final Long parentId;
    private List<ConstraintExportDTO> constraints = new ArrayList<>();

    public AttributeExportDTO(Action action, Long id, String name, AttributeType type, Long parentId) {
        super(action, id);
        this.name = name;
        this.type = type;
        this.parentId = parentId;
    }
    public void addConstraint(ConstraintExportDTO constraint) {
        if (constraints == null) {
            constraints = new ArrayList<>();
        }
        constraints.add(constraint);
    }

    public void deleteConstraint(ConstraintExportDTO constraint) {
        constraints.remove(constraint);
        if (constraints.isEmpty()) {
            constraints = null;
        }
    }

}
