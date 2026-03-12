package com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.attributeExportDTO;

import com.example.ERD_generator.ERDEngine.Domain.attribute.AttributeKind;
import com.example.ERD_generator.application.dto.requestDTO.classifier.Action;
import com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.constraintDTO.ConstraintExportDTO;
import com.example.ERD_generator.common.type.AttributeType;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Setter @Getter
public class LeafAttributeExportDTO extends AttributeExportDTO {
    private final AttributeType type;
    private List<ConstraintExportDTO> constraints;

    public LeafAttributeExportDTO(Action action, Long id, String name, AttributeType type,AttributeKind kind, Long refSchemaId) {
        super(action, id, name, kind, refSchemaId);
        this.type = type;
    }
}
