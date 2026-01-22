package application.dto.transformSourceDTO.relationalSourceDTO.constraintDTO;

import common.type.ConstraintType;

import java.util.List;

public interface ConstraintDTO {
    public ConstraintType getType();
    public List<String> getValue();
}
