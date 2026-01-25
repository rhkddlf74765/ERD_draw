package com.example.ERD_generator.application.dto.ParsedDTO;

import com.example.ERD_generator.application.dto.ParsedDTO.parsedDTOBuilder.ParsedDTOBuilder;
import com.example.ERD_generator.application.dto.ParsedDTO.parsedDTOBuilder.ParsedRelationshipDTOBUilder;
import com.example.ERD_generator.application.dto.classifier.Action;
import com.example.ERD_generator.application.dto.classifier.EntryType;

import java.util.ArrayList;
import java.util.List;

public class ParsedRelationshipDTO implements ParsedDTO {

    private final int lineNum;
    private final String name;
    private final List<ParsedParticipantDTO> dominants;
    private final ParsedParticipantDTO subordinate;
    private final Action action;

    public ParsedRelationshipDTO(ParsedRelationshipDTOBUilder builder) {
        this.lineNum = builder.getLineNum();
        this.name = builder.getName();
        this.dominants = builder.getDominants();
        this.subordinate = builder.getSubordinate();
        this.action = builder.getAction();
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
        sb.append("[RelationshipDTO] name = ").append(name).append("\nline = ").append(lineNum).append("\naction = ").append(action)
                .append("\ndominants : \n    ").append(dominants).append("\n").append("subordinate : \n    ").append(subordinate).append("\n");
        return sb.toString();
    }

    @Override
    public Action getAction() {
        return action;
    }

    @Override
    public EntryType getEntryType() {
        return EntryType.RELATIONSHIP;
    }

    @Override
    public int getLineNum() {
        return lineNum;
    }
}
