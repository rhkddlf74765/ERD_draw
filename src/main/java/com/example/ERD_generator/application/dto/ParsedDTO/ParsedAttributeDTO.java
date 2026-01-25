package com.example.ERD_generator.application.dto.ParsedDTO;

import com.example.ERD_generator.application.dto.ParsedDTO.parsedDTOBuilder.ParsedAttributeDTOBuilder;
import com.example.ERD_generator.application.dto.classifier.Action;
import com.example.ERD_generator.application.dto.classifier.EntryType;
import com.example.ERD_generator.application.dto.ParsedDTO.parsedConstraintDTO.ParsedConstraintDTO;
import com.example.ERD_generator.common.type.AttributeType;

import java.util.ArrayList;
import java.util.List;

public class ParsedAttributeDTO implements ParsedDTO {

    private final int lineNum;
    private final Action action;
    private final int entityLineNum;
    private final String name;
    private final AttributeType attributeType;
    private final List<ParsedConstraintDTO> constraints;

    public ParsedAttributeDTO(ParsedAttributeDTOBuilder builder) {
        this.lineNum = builder.getLineNum();
        this.action = builder.getAction();
        this.entityLineNum = builder.getEntityLineNum();
        this.name = builder.getName();
        this.attributeType = builder.getType();
        this.constraints = builder.getConstraints();
    }

    public int getEntityLineNum() {
        return entityLineNum;
    }

    public String getName() {
        return name;
    }

    public AttributeType getAttributeType() {
        return attributeType;
    }

    public List<ParsedConstraintDTO> getConstraints() {
        return constraints;
    }

    public AttributeType getType(){
        return attributeType;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("[AttributeDTO] \nEntityLineNum = ").append(entityLineNum).append("\nline = ").append(lineNum).append("\nattrName = ").append(name).append("\ntype = ").append(attributeType).append("\nconstraints = ").append(constraints).append("\n");
        return sb.toString();
    }

    @Override
    public Action getAction() {
        return action;
    }

    @Override
    public EntryType getEntryType() {
        return EntryType.ATTRIBUTE;
    }

    @Override
    public int getLineNum() {
        return lineNum;
    }
}
