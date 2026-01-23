package com.example.ERD_generator.common;

import ERDEngine.Domain.Constraints.*;
import com.example.ERD_generator.ERDEngine.Domain.Constraints.Constraint;
import com.example.ERD_generator.ERDEngine.Domain.Constraints.DefaultConstraint;
import com.example.ERD_generator.ERDEngine.Domain.Constraints.FlagConstraint;
import com.example.ERD_generator.ERDEngine.Domain.Constraints.ForeignKeyConstraint;
import com.example.ERD_generator.common.type.ConstraintType;

import java.util.List;
import java.util.UUID;

public class ConstraintFactory {
    public static Constraint createConstraint(ConstraintType type, List<String> params) {
        return switch (type){
            case ConstraintType.DEFAULT -> new DefaultConstraint(params.get(0));
            case ConstraintType.FOREIGN_KEY -> new ForeignKeyConstraint(UUID.fromString(params.get(0)), UUID.fromString(params.get(1)));
            default -> new FlagConstraint(type);
        };
    }
}
