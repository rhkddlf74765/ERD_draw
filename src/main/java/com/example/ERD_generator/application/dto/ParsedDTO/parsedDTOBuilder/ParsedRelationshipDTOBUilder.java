package com.example.ERD_generator.application.dto.ParsedDTO.parsedDTOBuilder;

import com.example.ERD_generator.application.dto.ParsedDTO.ParsedParticipantDTO;
import com.example.ERD_generator.application.dto.ParsedDTO.ParsedRelationshipDTO;

import java.util.ArrayList;
import java.util.List;

public class ParsedRelationshipDTOBUilder extends ParsedDTOBuilder<ParsedRelationshipDTOBUilder>{

    private String name;
    private List<ParsedParticipantDTO> dominants = new ArrayList<>();
    private ParsedParticipantDTO subordinate;

    public ParsedRelationshipDTOBUilder name(String name) {
        this.name = name;
        return this;
    }

    public ParsedRelationshipDTOBUilder addDominant(ParsedParticipantDTO dominant) {
        this.dominants.add(dominant);
        return this;
    }

    public ParsedRelationshipDTOBUilder subordinate(ParsedParticipantDTO subordinate) {
        this.subordinate = subordinate;
        return this;
    }

    public String getName() { return name; }
    public List<ParsedParticipantDTO> getDominants() { return dominants; }
    public ParsedParticipantDTO getSubordinate() { return subordinate; }

    @Override
    protected ParsedRelationshipDTOBUilder self() { return this; }

    @Override
    public ParsedRelationshipDTO build() {
        return new ParsedRelationshipDTO(this);
    }
}
