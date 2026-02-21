package com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO;

import com.example.ERD_generator.application.dto.requestDTO.classifier.Action;
import com.example.ERD_generator.common.type.Cardinality;
import com.example.ERD_generator.common.type.Participation;
import lombok.Getter;

import java.util.UUID;

@Getter
public class ParticipantExportDTO extends SchemaExportDTO {

    private final Cardinality cardi;
    private final Participation parti;
    public ParticipantExportDTO(Long entityId, Action action, Cardinality cardi, Participation parti ) {
        super(action, entityId);
        this.cardi = cardi;
        this.parti = parti;
    }

}
