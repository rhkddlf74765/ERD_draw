package com.example.ERD_generator.ERDEngine.Domain.Constraints;

import com.example.ERD_generator.common.type.ConstraintType;

import java.util.List;

public class DefaultConstraint extends Constraint {
    private String value;

    public DefaultConstraint(String value) {
        super(ConstraintType.DEFAULT);
        this.value = value;
    }

    public List<String> getValue() {
        return List.of(value);
    }
    public void setValue(String value) {
        this.value = value;
    }
}
