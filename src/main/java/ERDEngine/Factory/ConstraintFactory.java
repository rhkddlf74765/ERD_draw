package ERDEngine.Factory;

import ERDEngine.Domain.Constraints.*;
import ERDEngine.Domain.Constraints.*;
import common.type.ConstraintType;

import java.util.List;

public class ConstraintFactory {
    public static Constraint createConstraint(ConstraintType type, List<String> params) {
        return switch (type){
            case ConstraintType.DEFAULT -> new DefaultConstraint(params.get(0));
            case ConstraintType.FOREIGN_KEY -> new ForeignKeyConstraint(params.get(0), params.get(1));
            default -> new FlagConstraint(type);
        };
    }
}
