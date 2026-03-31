package com.example.ERD_generator.application.dto.requestDTO.ParsedDTO;

import com.example.ERD_generator.ERDEngine.Domain.attribute.AttributeKind;
import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.parsedConstraintDTO.ParsedConstraintDTO;
import com.example.ERD_generator.common.type.AttributeType;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.util.List;

@Getter
@SuperBuilder
public class ParsedAttributeDTO extends ParsedDTO {

    private final String name;

    // composite attribute일 경우 필요
    private final String childName;

    private final AttributeType attributeType;

    // attribute의 종류를 구분
    private final AttributeKind attributeKind;

    private final List<ParsedConstraintDTO> constraints;

    @Override
    public String toString() {
        return "ParsedAttributeDTO{" +
                "name='" + name + '\'' +
                ", attributeType=" + attributeType +
                ", attributeKind=" + attributeKind +
                ", constraints=" + constraints +
                ", childName='" + childName + '\'' +
                '}';
    }

}
