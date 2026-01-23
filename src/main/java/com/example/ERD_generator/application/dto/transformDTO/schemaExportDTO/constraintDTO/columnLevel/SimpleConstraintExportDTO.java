package com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.constraintDTO.columnLevel;

import com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.constraintDTO.ConstraintExportDTO;
import com.example.ERD_generator.common.type.ConstraintType;

import java.util.List;

public class SimpleConstraintExportDTO implements ConstraintExportDTO {

    ConstraintType type;
    public SimpleConstraintExportDTO(ConstraintType type) {
        this.type = type;
    }

    @Override
    public List<String> getValue(){
        return null;
    }
    @Override
    public ConstraintType getType() {
        return type;
    }
}
