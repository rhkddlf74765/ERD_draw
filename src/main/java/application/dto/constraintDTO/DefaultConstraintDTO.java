package application.dto.constraintDTO;

import common.type.ConstraintType;

public class DefaultConstraintDTO implements ConstraintDTO {
    private final String value;
    public DefaultConstraintDTO(String value) { this.value = value; }
    @Override public ConstraintType getType() { return ConstraintType.DEFAULT; }
    public String getValue() { return value; }
}
