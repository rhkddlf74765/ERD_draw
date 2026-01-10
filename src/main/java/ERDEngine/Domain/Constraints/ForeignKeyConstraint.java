package ERDEngine.Domain.Constraints;

import common.type.ConstraintType;

public class ForeignKeyConstraint extends Constraint {
    private String referenceEntityId;
    private String referenceAttributeId;

    public ForeignKeyConstraint(String referenceEntityId, String referenceAttributeId) {
        super(ConstraintType.FOREIGN_KEY);
        this.referenceEntityId = referenceEntityId;
        this.referenceAttributeId = referenceAttributeId;
    }
    public String getReferenceEntityId() {
        return referenceEntityId;
    }
    public String getReferenceAttributeId() {
        return referenceAttributeId;
    }
}
