package com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO;

import com.example.ERD_generator.application.dto.classifier.Action;

import java.util.UUID;

public class ParticipantExportDTO extends SchemaExportDTO {

    public ParticipantExportDTO(UUID entityId, Action action ) {
        super(action, entityId);
    }

}
