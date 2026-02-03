package com.example.ERD_generator.ERDEngine.Domain.Constraints;

import com.example.ERD_generator.common.type.ConstraintType;

import java.util.List;

public class FlagConstraint extends Constraint {
    public FlagConstraint(ConstraintType type) {
        super(type);
    }

    @Override
    public List<String> getValue(){
        return List.of();
    }
}
