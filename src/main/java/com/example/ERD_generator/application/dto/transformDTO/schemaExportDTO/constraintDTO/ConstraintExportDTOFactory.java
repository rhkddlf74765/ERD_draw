package com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.constraintDTO;

import com.example.ERD_generator.ERDEngine.Domain.Constraints.Constraint;
import com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.constraintDTO.columnLevel.DefaultConstraintExportDTO;
import com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.constraintDTO.columnLevel.SimpleConstraintExportDTO;
import com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.constraintDTO.tableLevel.FKConstraintExportDTO;
import com.example.ERD_generator.common.type.ConstraintType;

import java.util.List;
import java.util.UUID;

public class ConstraintExportDTOFactory {
    public static ConstraintExportDTO createConstraintDTO(Constraint con) {
        List<String> values = con.getValue();
        return switch (con.getType()){
            case PRIMARY_KEY -> new SimpleConstraintExportDTO(ConstraintType.PRIMARY_KEY);
            case FOREIGN_KEY -> new FKConstraintExportDTO(UUID.fromString(values.get(0)), UUID.fromString(values.get(1)));
            case UNIQUE_KEY -> new SimpleConstraintExportDTO(ConstraintType.UNIQUE_KEY);
            case NOT_NULL -> new SimpleConstraintExportDTO(ConstraintType.NOT_NULL);
            case DEFAULT -> new DefaultConstraintExportDTO(values.getFirst());
        };
    }
}
