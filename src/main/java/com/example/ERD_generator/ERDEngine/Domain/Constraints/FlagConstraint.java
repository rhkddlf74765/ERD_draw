package com.example.ERD_generator.ERDEngine.Domain.Constraints;

import com.example.ERD_generator.common.type.ConstraintType;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import java.util.List;

@Entity
@DiscriminatorValue("FLAG")
public class FlagConstraint extends Constraint {

    public FlagConstraint() {}

    public FlagConstraint(ConstraintType type) {
        super(type);
    }

    @Override
    public List<String> getValue(){
        return List.of();
    }
}
