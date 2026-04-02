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

    @Column(name = "ref_table_id")
    private Long refTableId;

    public ForeignKeyConstraint() {}

    public ForeignKeyConstraint(Long refTableId) {
        super(ConstraintType.FOREIGN_KEY);
        this.refTableId = refTableId;
    }
    public Long getReferenceTableId() {
        return refTableId;
    }

    @Override
    public String getValue(){
        return refTableId.toString();
    }
}
