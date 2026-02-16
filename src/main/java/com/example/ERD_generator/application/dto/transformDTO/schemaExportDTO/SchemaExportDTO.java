package com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO;

import com.example.ERD_generator.application.dto.requestDTO.classifier.Action;
import com.example.ERD_generator.application.dto.transformDTO.TransformDTO;

import java.util.UUID;

public class SchemaExportDTO extends TransformDTO {
    protected final Action action;
    protected final Long id;

    public SchemaExportDTO(Action action, Long id) {
        this.action = action;
        this.id = id;
    }

    public Action getAction() {
        return action;
    }
    public Long getId() {
        return id;
    }
}
