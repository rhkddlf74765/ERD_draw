package ERDEngine.Domain.Constraints;

import common.type.ConstraintType;

import java.util.List;

public class FlagConstraint extends Constraint {
    public FlagConstraint(ConstraintType type) {
        super(type);
    }

    @Override
    public List<String> getValue(){
        return null;
    }
}
