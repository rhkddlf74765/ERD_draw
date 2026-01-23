package application.dto.transformDTO.schemaExportDTO.constraintDTO;

import common.type.ConstraintType;

import java.util.List;

public interface ConstraintExportDTO {
    public ConstraintType getType();
    public List<String> getValue();
}
