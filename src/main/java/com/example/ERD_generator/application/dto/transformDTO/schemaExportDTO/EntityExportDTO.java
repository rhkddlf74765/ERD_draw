package com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO;

import com.example.ERD_generator.application.dto.requestDTO.classifier.Action;
import lombok.Getter;

import java.util.UUID;

@Getter
public class EntityExportDTO extends SchemaExportDTO {
    private String name;

    public EntityExportDTO(Action action, Long id, String name) {
        super(action, id);
        this.name = name;
    }

    public void setName(String name) {
        this.name = name;
    }

}
