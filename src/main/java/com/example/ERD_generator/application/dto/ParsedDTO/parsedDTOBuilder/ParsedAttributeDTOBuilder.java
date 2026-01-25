package com.example.ERD_generator.application.dto.ParsedDTO.parsedDTOBuilder;

import com.example.ERD_generator.application.dto.ParsedDTO.ParsedAttributeDTO;
import com.example.ERD_generator.application.dto.ParsedDTO.parsedConstraintDTO.ParsedConstraintDTO;
import com.example.ERD_generator.common.type.AttributeType;

import java.util.ArrayList;
import java.util.List;

public class ParsedAttributeDTOBuilder extends ParsedDTOBuilder<ParsedAttributeDTOBuilder>{
    private int entityLineNum;
    private String name;
    private AttributeType type;
    private List<ParsedConstraintDTO> constraints = new ArrayList<>();

    public ParsedAttributeDTOBuilder entityLineNum(int entityLineNum) {
        this.entityLineNum = entityLineNum;
        return this;
    }

    public ParsedAttributeDTOBuilder name(String name) {
        this.name = name;
        return this;
    }

    public ParsedAttributeDTOBuilder type(AttributeType type) {
        this.type = type;
        return this;
    }

    public ParsedAttributeDTOBuilder addConstraint(ParsedConstraintDTO c) {
        this.constraints.add(c);
        return this;
    }

    public int getEntityLineNum() { return entityLineNum; }
    public String getName() { return name; }
    public AttributeType getType() { return type; }
    public List<ParsedConstraintDTO> getConstraints() { return constraints; }

    @Override
    protected ParsedAttributeDTOBuilder self() { return this; }

    @Override
    public ParsedAttributeDTO build() {
        return new ParsedAttributeDTO(this);
    }
}
