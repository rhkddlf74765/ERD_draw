package com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.parsedConstraintDTO;

import com.example.ERD_generator.common.type.ConstraintType;

import java.util.List;

public class ParsedDefaultConstraintDTO implements ParsedConstraintDTO {
    private final String value;
    public ParsedDefaultConstraintDTO(String value) { this.value = value; }
    @Override public ConstraintType getType() { return ConstraintType.DEFAULT; }
    @Override public List<String> getValues() { return List.of(value); }

    @Override public String toString() { return "[DefaultContraintDTO] value=" + value; }
}
