package com.example.ERD_generator.ERDEngine.Domain.Constraints;

import com.example.ERD_generator.common.type.ConstraintType;

import java.util.List;
import java.util.UUID;

public class ForeignKeyConstraint extends Constraint {
    private final UUID referenceEntityId;
    private final UUID referenceAttributeId;

    public ForeignKeyConstraint(UUID referenceEntityId, UUID referenceAttributeId) {
        super(ConstraintType.FOREIGN_KEY);
        this.referenceEntityId = referenceEntityId;
        this.referenceAttributeId = referenceAttributeId;
    }
    public UUID getReferenceEntityId() {
        return referenceEntityId;
    }
    public UUID getReferenceAttributeId() {
        return referenceAttributeId;
    }

    @Override
    public List<String> getValue(){
        return List.of(referenceEntityId.toString(), referenceAttributeId.toString());
    }
}
