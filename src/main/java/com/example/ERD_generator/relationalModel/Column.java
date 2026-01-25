package com.example.ERD_generator.relationalModel;

import com.example.ERD_generator.ERDEngine.Domain.Constraints.Constraint;
import com.example.ERD_generator.common.type.AttributeType;
import com.example.ERD_generator.common.type.ConstraintType;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;


public class Column {
    private String name;
    private final UUID id;
    private AttributeType type;
    private List<Constraint> constraints = new ArrayList<>();

    public Column(String name, UUID id, AttributeType type) {
        this.name = name;
        this.id = id;
        this.type = type;
    }

    public void addConstraint(Constraint constraint) {
        constraints.add(constraint);
    }

    public void deleteConstraint(ConstraintType type){
        for (Constraint con: constraints) {
            if (con.getType() == type) {
                constraints.remove(con);
                return;
            }
        }
    }

    public Constraint getConstraint(ConstraintType type) {
        for (Constraint constraint : constraints) {
            if (constraint.getType() == type) {
                return constraint;
            }
        }
        return null;
    }

    public boolean hasConstraint(ConstraintType type){
        return constraints.stream().anyMatch(c -> c.getType().equals(type));
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public AttributeType getType() { return type; }
    public List<Constraint> getConstraints() { return constraints; }
}
