package com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO;

import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationMappingType;
import com.example.ERD_generator.application.dto.requestDTO.classifier.Action;
import com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.attributeExportDTO.AttributeExportDTO;

import java.util.List;

public class RelationshipExportDTO extends SchemaExportDTO {
    private final String name;
    private final List<ParticipantExportDTO> dominants;
    private final ParticipantExportDTO subordinate;
    private final RelationMappingType type;
    private final List<AttributeExportDTO> attributes;

    public RelationshipExportDTO(String name, Long id, Action action, RelationMappingType type,
                                 List<ParticipantExportDTO> dominants, ParticipantExportDTO subordinate, List<AttributeExportDTO> attributes) {
        super(action, id);
        this.name = name;
        this.type = type;
        this.dominants = dominants;
        this.subordinate = subordinate;
        this.attributes = attributes;
    }

    public String getName() {
        return name;
    }

    public List<ParticipantExportDTO> getDominants() {
        return dominants;
    }

    public ParticipantExportDTO getSubordinate() {
        return subordinate;
    }

    public RelationMappingType getType() {
        return type;
    }

    public List<AttributeExportDTO> getAttributes() {return attributes;}
}
