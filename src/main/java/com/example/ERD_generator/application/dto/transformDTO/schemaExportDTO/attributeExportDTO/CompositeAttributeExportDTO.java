package com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.attributeExportDTO;

import com.example.ERD_generator.ERDEngine.Domain.attribute.AttributeKind;
import com.example.ERD_generator.application.dto.requestDTO.classifier.Action;
import com.example.ERD_generator.common.type.AttributeType;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

public class CompositeAttributeExportDTO extends AttributeExportDTO {

    @Setter
    private List<AttributeExportDTO> childs = new ArrayList<>();

    public CompositeAttributeExportDTO(Action action, Long id, String name, Long refSchemaId) {
        super(action, id, name, AttributeKind.COMPOSITE, refSchemaId);
    }
}
