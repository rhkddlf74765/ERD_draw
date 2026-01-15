package application.dto.constraintDTO;

import common.type.ConstraintType;

import java.util.List;

public class DefaultConstraintDTO implements ConstraintDTO{
    private final String value;
    public DefaultConstraintDTO(String value) { this.value = value; }
    @Override public ConstraintType getType() { return ConstraintType.DEFAULT; }
    @Override public List<String> getValues() { return List.of(value); }

    @Override public String toString() { return "[DefaultContraintDTO] value=" + value; }
}
