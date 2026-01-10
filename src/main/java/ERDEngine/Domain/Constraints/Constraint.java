package ERDEngine.Domain.Constraints;

import common.type.ConstraintType;

public abstract class Constraint {
    private ConstraintType type;

    protected Constraint(ConstraintType type) {
        this.type = type;
    }

    public ConstraintType getType() {
        return type;
    }
    public void setType(ConstraintType type) {this.type = type;}
}
