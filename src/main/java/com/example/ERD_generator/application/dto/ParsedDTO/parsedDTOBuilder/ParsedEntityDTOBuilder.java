package com.example.ERD_generator.application.dto.ParsedDTO.parsedDTOBuilder;

import com.example.ERD_generator.application.dto.ParsedDTO.ParsedEntityDTO;

public class ParsedEntityDTOBuilder extends ParsedDTOBuilder<ParsedEntityDTOBuilder>{
    private String name;

    public ParsedEntityDTOBuilder name(String name) {
        this.name = name;
        return this;
    }

    public String getName() { return name; }

    @Override
    protected ParsedEntityDTOBuilder self() { return this; }

    @Override
    public ParsedEntityDTO build() {
        return new ParsedEntityDTO(this);
    }
}
