package com.example.ERD_generator.application.dto.requestDTO.ParsedDTO;

import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;

import java.util.List;

public class ParsedRelationshipDTO implements ParsedDTO {

    private final String name;
    private final List<ParsedParticipantDTO> dominants;
    private final ParsedParticipantDTO subordinate;

    public ParsedRelationshipDTO(String name, List<ParsedParticipantDTO> dominants, ParsedParticipantDTO subordinate) {
        this.name = name;
        this.dominants = dominants;
        this.subordinate = subordinate;
    }


    public List<ParsedParticipantDTO> getDominants() {
        return dominants;
    }

    public ParsedParticipantDTO getSubordinate() {
        return subordinate;
    }

    public String getName(){
        return name;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("[RelationshipDTO] name = ").append(name)
                .append("\ndominants : \n    ").append(dominants).append("\n").append("subordinate : \n    ").append(subordinate).append("\n");
        return sb.toString();
    }

    @Override
    public EntryType getEntryType() {
        return EntryType.RELATIONSHIP;
    }
}
