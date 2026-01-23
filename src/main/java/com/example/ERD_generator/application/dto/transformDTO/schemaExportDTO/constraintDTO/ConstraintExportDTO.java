package com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.constraintDTO;

import com.example.ERD_generator.common.type.ConstraintType;

import java.util.List;

public interface ConstraintExportDTO {
    public ConstraintType getType();
    public List<String> getValue();
}
