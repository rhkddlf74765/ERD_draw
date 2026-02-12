package com.example.ERD_generator.ERDEngine.Domain.Constraints;

import com.example.ERD_generator.common.type.ConstraintType;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import java.util.List;

@Entity
@DiscriminatorValue("DEFAULT")
public class DefaultConstraint extends Constraint {

    @Column(name = "default_value")
    private String value;

    public DefaultConstraint() {}

    public DefaultConstraint(String value) {
        super(ConstraintType.DEFAULT);
        this.value = value;
    }

    @Override
    public List<String> getValue() {
        return List.of(value);
    }
    public void setValue(String value) {
        this.value = value;
    }
}
