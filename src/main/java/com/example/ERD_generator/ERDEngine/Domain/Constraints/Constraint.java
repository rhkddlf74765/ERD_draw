package com.example.ERD_generator.ERDEngine.Domain.Constraints;

import com.example.ERD_generator.common.type.ConstraintType;

import java.util.List;

public abstract class Constraint {
    private final ConstraintType type;

    protected Constraint(ConstraintType type) {
        this.type = type;
    }

    public ConstraintType getType() {
        return type;
    }
    public abstract List<String> getValue();
}
