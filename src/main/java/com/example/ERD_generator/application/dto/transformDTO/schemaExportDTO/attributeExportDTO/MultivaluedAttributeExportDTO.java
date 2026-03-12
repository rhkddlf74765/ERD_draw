package com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.attributeExportDTO;

import com.example.ERD_generator.ERDEngine.Domain.attribute.AttributeKind;
import com.example.ERD_generator.application.dto.requestDTO.classifier.Action;
import com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.constraintDTO.ConstraintExportDTO;
import com.example.ERD_generator.common.type.AttributeType;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter @Setter
public class MultivaluedAttributeExportDTO extends AttributeExportDTO {

    private final AttributeType type;
    private List<ConstraintExportDTO> constraints;

    public MultivaluedAttributeExportDTO(Action action, Long id, String name, AttributeType type, Long refSchemaId) {
        super(action, id, name, AttributeKind.MULTIVALUED, refSchemaId);
        this.type = type;
    }

}
