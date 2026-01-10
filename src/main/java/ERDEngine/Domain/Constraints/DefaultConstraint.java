package ERDEngine.Domain.Constraints;

import common.type.ConstraintType;

public class DefaultConstraint extends Constraint {
    private String value;

    public DefaultConstraint(String value) {
        super(ConstraintType.DEFAULT);
        this.value = value;
    }

    public String getValue() {
        return value;
    }
    public void setValue(String value) {
        this.value = value;
    }
}
