package com.example.ERD_generator.application.dto.ParsedDTO;

import com.example.ERD_generator.application.dto.ParsedDTO.parsedDTOBuilder.ParsedEntityDTOBuilder;
import com.example.ERD_generator.application.dto.classifier.Action;
import com.example.ERD_generator.application.dto.classifier.EntryType;

public class ParsedEntityDTO implements ParsedDTO {

    private final String name;
    private final Action action;
    private final int lineNum;

    public ParsedEntityDTO(ParsedEntityDTOBuilder builder) {
        this.name = builder.getName();
        this.action = builder.getAction();
        this.lineNum = builder.getLineNum();
    }

    public String getName() {
        return name;
    }

    @Override
    public String toString(){
        StringBuilder sb = new StringBuilder();
        sb.append("[EntityDTO]\n name = ").append(name).append("\n action = ").append(action).append("\n Line = ").append(lineNum);
        return sb.toString();
    }

    @Override
    public Action getAction() {
        return action;
    }

    @Override
    public EntryType getEntryType() {
        return EntryType.ENTITY;
    }

    @Override
    public int getLineNum() {
        return lineNum;
    }
}
