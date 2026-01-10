package ERDEngine.Domain;

import ERDEngine.Domain.Constraints.Constraint;
import common.type.AttributeType;
import common.type.ConstraintType;

import java.util.List;
import java.util.UUID;

public class Attribute {

    private final String id;
    private String name;
    private AttributeType type;
    private List<Constraint> constraints;

    public Attribute(String name, AttributeType type, List<Constraint> constraints) {
        this.id = UUID.randomUUID().toString();
        this.name = name;
        this.type = type;
        this.constraints = constraints;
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

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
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

    public String getId() {
        return id;
    }
}
