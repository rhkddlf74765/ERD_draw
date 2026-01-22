package application.dto.transformSourceDTO.relationalSourceDTO.constraintDTO.columnLevel;

import application.dto.transformSourceDTO.relationalSourceDTO.constraintDTO.ConstraintDTO;
import common.type.ConstraintType;

import java.util.List;

public class DefaultConstraintDTO implements ConstraintDTO {
    private String value;
    public DefaultConstraintDTO(String value) {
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
