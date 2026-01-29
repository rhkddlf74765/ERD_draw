package com.example.ERD_generator.application.dto.requestDTO.ParsedDTO;

import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;

public class ParsedEntityDTO implements ParsedDTO {

    private final String name;

    public ParsedEntityDTO(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    @Override
    public String toString(){
        StringBuilder sb = new StringBuilder();
        sb.append("[EntityDTO]\n name = ").append(name);
        return sb.toString();
    }


    @Override
    public EntryType getEntryType() {
        return EntryType.ENTITY;
    }
}
