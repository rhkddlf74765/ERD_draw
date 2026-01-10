package ERDEngine.Factory;

import ERDEngine.Domain.Constraints.*;
import ERDEngine.Schema.Domain.Constraints.*;
import common.type.ConstraintType;

public class ConstraintFactory {
    public static Constraint createConstraint(ConstraintType type, String... params) {
        return switch (type){
            case ConstraintType.DEFAULT -> new DefaultConstraint(params[0]);
            case ConstraintType.FOREIGN_KEY -> new ForeignKeyConstraint(params[0], params[1]);
            default -> new FlagConstraint(type);
        };
    }
}
