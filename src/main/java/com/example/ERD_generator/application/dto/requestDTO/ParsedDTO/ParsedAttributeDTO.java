package com.example.ERD_generator.application.dto.requestDTO.ParsedDTO;

import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.parsedConstraintDTO.ParsedConstraintDTO;
import com.example.ERD_generator.common.type.AttributeType;

import java.util.List;

public class ParsedAttributeDTO implements ParsedDTO {

    private final int entityLineNum;
    private final String name;
    private final AttributeType attributeType;
    private final List<ParsedConstraintDTO> constraints;

    public ParsedAttributeDTO(int entityLineNum, String name, AttributeType attributeType, List<ParsedConstraintDTO> constraints) {
        this.entityLineNum = entityLineNum;
        this.name = name;
        this.attributeType = attributeType;
        this.constraints = constraints;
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
        sb.append("[AttributeDTO] \nEntityLineNum = ").append(entityLineNum).append("\nattrName = ").append(name).append("\ntype = ").append(attributeType).append("\nconstraints = ").append(constraints).append("\n");
        return sb.toString();
    }

    @Override
    public EntryType getEntryType() {
        return EntryType.ATTRIBUTE;
    }
}
