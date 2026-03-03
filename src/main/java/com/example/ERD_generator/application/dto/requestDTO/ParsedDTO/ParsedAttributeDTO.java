package com.example.ERD_generator.application.dto.requestDTO.ParsedDTO;

import com.example.ERD_generator.ERDEngine.Domain.attribute.AttributeKind;
import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.parsedConstraintDTO.ParsedConstraintDTO;
import com.example.ERD_generator.common.type.AttributeType;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class ParsedAttributeDTO implements ParsedDTO {

    private final int parentLineNum;
    private final String name;

    // composite attribute일 경우 필요
    private final String childName;

    private final AttributeType attributeType;

    // attribute의 종류를 구분
    private final AttributeKind attributeKind;

    private final List<ParsedConstraintDTO> constraints;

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
