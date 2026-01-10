package application.dto.constraintDTO;

import common.type.ConstraintType;

public class FlagConstraintDTO implements ConstraintDTO {
    private final ConstraintType type;
    public FlagConstraintDTO(ConstraintType type) { this.type = type; }
    @Override public ConstraintType getType() { return type; }
}
