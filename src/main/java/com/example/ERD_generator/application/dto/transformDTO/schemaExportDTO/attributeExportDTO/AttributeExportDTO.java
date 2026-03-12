package com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.attributeExportDTO;

import com.example.ERD_generator.ERDEngine.Domain.attribute.AttributeKind;
import com.example.ERD_generator.application.dto.requestDTO.classifier.Action;
import com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.SchemaExportDTO;
import com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.constraintDTO.ConstraintExportDTO;
import com.example.ERD_generator.common.type.AttributeType;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;

@Getter
public class AttributeExportDTO extends SchemaExportDTO {
    private final String name;
    private final AttributeKind kind;
    private final Long refSchemaId;

    public AttributeExportDTO(Action action, Long id, String name, AttributeKind kind,Long refSchemaId) {
        super(action, id);
        this.name = name;
        this.kind = kind;
        this.refSchemaId = refSchemaId;
    }
}
