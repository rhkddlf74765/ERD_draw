package com.example.ERD_generator.ERDEngine.Domain.Constraints;

import com.example.ERD_generator.common.type.ConstraintType;
import jakarta.persistence.*;

import java.util.List;

@Entity
@Table(name = "attribute_constraint")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "constraint_category")
public abstract class Constraint {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "constraint_type", nullable = false)
    private ConstraintType type;

    protected Constraint() {}
    protected Constraint(ConstraintType type) {
        this.type = type;
    }

    public ConstraintType getType() {
        return type;
    }
    public abstract List<String> getValue();
}
