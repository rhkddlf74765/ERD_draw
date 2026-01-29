package com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.parsedConstraintDTO;

import com.example.ERD_generator.common.type.ConstraintType;

import java.util.List;

public interface ParsedConstraintDTO {
    ConstraintType getType();
    List<String> getValues();
}
