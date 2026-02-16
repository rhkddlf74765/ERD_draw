package com.example.ERD_generator.application.dto.requestDTO.ParsedDTO;

import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.parsedConstraintDTO.ParsedConstraintDTO;
import com.example.ERD_generator.common.type.AttributeType;

import java.util.List;

public class ParsedAttributeDTO implements ParsedDTO {

    private final int parentLineNum;
    private final String name;
    private final AttributeType attributeType;
    private final List<ParsedConstraintDTO> constraints;

    public ParsedAttributeDTO(int parentLineNum, String name, AttributeType attributeType, List<ParsedConstraintDTO> constraints) {
        this.parentLineNum = parentLineNum;
        this.name = name;
        this.attributeType = attributeType;
        this.constraints = constraints;
    }

    public int getParentLineNum() {
        return parentLineNum;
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
        return "ParsedAttributeDTO{" +
                "parentLineNum=" + parentLineNum +
                ", name='" + name + '\'' +
                ", attributeType=" + attributeType +
                ", constraints=" + constraints +
                '}';
    }

    @Override
    public EntryType getEntryType() {
        return EntryType.ATTRIBUTE;
    }
}
