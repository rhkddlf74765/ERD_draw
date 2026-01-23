package application.dto.transformDTO.schemaExportDTO.constraintDTO.columnLevel;

import application.dto.transformDTO.schemaExportDTO.constraintDTO.ConstraintExportDTO;
import common.type.ConstraintType;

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
