package com.example.ERD_generator.ERDEngine.Domain.Constraints;

import com.example.ERD_generator.common.type.ConstraintType;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import java.util.List;
import java.util.UUID;

@Entity
@DiscriminatorValue("FOREIGN_KEY")
public class ForeignKeyConstraint extends Constraint {

    @Column(name = "ref_entity_id")
    private Long referenceEntityId;

    @Column(name = "ref_attr_id")
    private Long referenceAttributeId;

    public ForeignKeyConstraint() {}

    public ForeignKeyConstraint(Long referenceEntityId, Long referenceAttributeId) {
        super(ConstraintType.FOREIGN_KEY);
        this.referenceEntityId = referenceEntityId;
        this.referenceAttributeId = referenceAttributeId;
    }
    public Long getReferenceEntityId() {
        return referenceEntityId;
    }
    public Long getReferenceAttributeId() {
        return referenceAttributeId;
    }

    @Override
    public List<String> getValue(){
        return List.of(referenceEntityId.toString(), referenceAttributeId.toString());
    }
}
