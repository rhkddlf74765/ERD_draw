package com.example.ERD_generator.application.dto.requestDTO.ParsedDTO;

import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import lombok.Getter;
import lombok.experimental.SuperBuilder;

import java.util.List;

@Getter
@SuperBuilder
public class ParsedRelationshipDTO extends ParsedDTO {

    private final String name;
    private final List<ParsedParticipantDTO> participantDTOS;

    public ParsedRelationshipDTO(String name, List<ParsedParticipantDTO> participantDTOS) {
        this.name = name;
        this.participantDTOS = participantDTOS;
    }

    @Override
    public String toString() {
        return "ParsedRelationshipDTO{" +
                "name='" + name + '\'' +
                ", participantDTOS=" + participantDTOS +
                '}';
    }
}
