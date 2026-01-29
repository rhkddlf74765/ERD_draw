package com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO;

import com.example.ERD_generator.application.dto.requestDTO.classifier.Action;
import com.example.ERD_generator.common.type.Cardinality;
import com.example.ERD_generator.common.type.Participation;

import java.util.UUID;

public class ParticipantExportDTO extends SchemaExportDTO {

    private final Cardinality cardi;
    private final Participation parti;
    public ParticipantExportDTO(UUID entityId, Action action, Cardinality cardi, Participation parti ) {
        super(action, entityId);
        this.cardi = cardi;
        this.parti = parti;
    }

    public Cardinality getCardi() {
        return cardi;
    }

    public Participation getParti() {
        return parti;
    }
}
