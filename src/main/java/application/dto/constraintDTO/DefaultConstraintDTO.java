package application.dto.constraintDTO;

import common.type.ConstraintType;

public class DefaultConstraintDTO implements ConstraintDTO {
    private final String defaultValue;
    public DefaultConstraintDTO(String value) { this.defaultValue = value; }
    @Override public ConstraintType getType() { return ConstraintType.DEFAULT; }
    public String getDefaultValue() { return defaultValue; }
}
