package com.example.ERD_generator.common;

import com.example.ERD_generator.ERDEngine.Domain.Constraints.Constraint;
import com.example.ERD_generator.ERDEngine.Domain.Constraints.DefaultConstraint;
import com.example.ERD_generator.ERDEngine.Domain.Constraints.FlagConstraint;
import com.example.ERD_generator.ERDEngine.Domain.Constraints.ForeignKeyConstraint;
import com.example.ERD_generator.common.type.ConstraintType;

import java.util.List;
import java.util.UUID;

public class ConstraintFactory {
    public static Constraint createConstraint(ConstraintType type, String param) {
        return switch (type){
            case ConstraintType.DEFAULT -> new DefaultConstraint(param);
            case ConstraintType.FOREIGN_KEY -> new ForeignKeyConstraint(Long.parseLong(param));
            default -> new FlagConstraint(type);
        };
    }

    /**
     * Deep copy
     * @param original
     * @return
     */
    public static Constraint createCopy(Constraint original) {
        return switch (original.getType()) {
            case ConstraintType.DEFAULT -> new DefaultConstraint(original.getValue());
            case ConstraintType.FOREIGN_KEY -> new ForeignKeyConstraint(Long.parseLong(original.getValue()));
            default -> new FlagConstraint(original.getType());
        };
    }
}
