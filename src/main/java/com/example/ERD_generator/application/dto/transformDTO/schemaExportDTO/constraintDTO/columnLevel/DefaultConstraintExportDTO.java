package com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.constraintDTO.columnLevel;

import com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.constraintDTO.ConstraintExportDTO;
import com.example.ERD_generator.common.type.ConstraintType;

import java.util.List;

public class DefaultConstraintExportDTO implements ConstraintExportDTO {
    private final String value;
    public DefaultConstraintExportDTO(String value) {
        this.value = value;
    }

    @Override
    public List<String> getValue() {
        return List.of(value);
    }

    @Override
    public ConstraintType getType() {
        return ConstraintType.DEFAULT;
    }
}
