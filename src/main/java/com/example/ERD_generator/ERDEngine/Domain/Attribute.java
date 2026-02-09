package com.example.ERD_generator.ERDEngine.Domain;

import com.example.ERD_generator.ERDEngine.Domain.Constraints.Constraint;
import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import com.example.ERD_generator.common.type.AttributeType;
import com.example.ERD_generator.common.type.ConstraintType;
import jakarta.persistence.*;

import java.util.List;

@Entity
@Table(name = "attribute_element")
public class Attribute extends SchemaElement{

    @Id
    @Column(name = "id")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "data_type", nullable = false)
    private AttributeType type;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "attribute_id")
    private List<Constraint> constraints;

    public Attribute() {}

    public Attribute(String name, Long userId, AttributeType type) {
        super(name, EntryType.ATTRIBUTE, userId);
        this.name = name;
        this.type = type;
    }


    public void addConstraint(Constraint constraint) {
        if (constraints == null) return;
        if (hasConstraint(constraint.getType())) throw new IllegalArgumentException("Constraint duplicated");
        constraints.add(constraint);
    }

    public void deleteConstraint(ConstraintType type) {
        for (Constraint constraint : constraints) {
            if (constraint.getType() == type) {
                constraints.remove(constraint);
                return;
            }
        }
        throw new IllegalArgumentException("Constraint not found");
    }

    public Constraint getConstraint(ConstraintType constraintType) {
        if (constraints == null) return null;
        for (Constraint constraint : constraints) {
            if (constraint.getType().equals(constraintType)) {
                return constraint;
            }
        }
        return null;
    }

    public boolean hasConstraint(ConstraintType constraintType) {
        if (constraints == null) return false;
        for (Constraint constraint : constraints) {
            if (constraint.getType().equals(constraintType)) {
                return true;
            }
        }
        return false;
    }

    public AttributeType getType() {
        return type;
    }

    public void setType(String s) {
        this.type = AttributeType.fromString(s);
    }

    public List<Constraint> getConstraints() {
        return constraints;
    }

    public void setConstraints(List<Constraint> constraints) {
        this.constraints = constraints;
    }

}
