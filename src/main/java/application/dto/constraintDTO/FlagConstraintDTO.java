package application.dto.constraintDTO;

import common.type.ConstraintType;

import java.util.List;

public class FlagConstraintDTO implements ConstraintDTO {
    private final ConstraintType type;
    public FlagConstraintDTO(ConstraintType type) { this.type = type; }
    @Override public ConstraintType getType() { return type; }
    @Override public List<String> getValues() { return null; }
    @Override public String toString() { return "[FlagConstraintDTO] type=" + type; }
}
