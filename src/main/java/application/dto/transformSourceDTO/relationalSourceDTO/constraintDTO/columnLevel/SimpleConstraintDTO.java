package application.dto.transformSourceDTO.relationalSourceDTO.constraintDTO.columnLevel;

import application.dto.transformSourceDTO.relationalSourceDTO.constraintDTO.ConstraintDTO;
import common.type.ConstraintType;

import java.util.List;

public class SimpleConstraintDTO implements ConstraintDTO {

    ConstraintType type;
    public SimpleConstraintDTO(ConstraintType type) {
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
