package application.dto.transformDTO.schemaExportDTO.constraintDTO.columnLevel;

import application.dto.transformDTO.schemaExportDTO.constraintDTO.ConstraintExportDTO;
import common.type.ConstraintType;

import java.util.List;

public class DefaultConstraintExportDTO implements ConstraintExportDTO {
    private String value;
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
