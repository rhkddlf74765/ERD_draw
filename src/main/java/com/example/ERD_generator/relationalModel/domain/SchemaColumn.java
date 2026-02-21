package com.example.ERD_generator.relationalModel.domain;

import com.example.ERD_generator.ERDEngine.Domain.Constraints.Constraint;
import com.example.ERD_generator.common.type.AttributeType;
import com.example.ERD_generator.common.type.ConstraintType;
import jakarta.persistence.*;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;


@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "schema_column")
public class SchemaColumn {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name")
    private String name;

    @Column(name = "type", nullable = false)
    @Enumerated(EnumType.STRING)
    private AttributeType type;

    @OneToMany(cascade = CascadeType.ALL)
    @JoinColumn(name = "column_id")
    private List<Constraint> constraints = new ArrayList<>();

    @Column(name = "is_primary_key", nullable = false)
    private boolean isPrimaryKey = false;

    public SchemaColumn(String name, AttributeType type) {
        this.name = name;
        this.type = type;
    }

    public void addConstraint(Constraint constraint) {

        if (constraint.getType() == ConstraintType.PRIMARY_KEY) {
            if (isPrimaryKey){
                throw new IllegalArgumentException("이미 PK 제약 조건이 존재함");
            }
            isPrimaryKey = true;
        }
        constraints.add(constraint);
    }

    public void deleteConstraint(ConstraintType type){
        if (type == ConstraintType.PRIMARY_KEY && isPrimaryKey) {
            isPrimaryKey = false;
        }
        constraints.removeIf(c -> c.getType() == type);
    }

    public Constraint getConstraint(ConstraintType type) {
        return constraints.stream()
                .filter(c -> c.getType() == type)
                .findFirst()
                .orElse(null);
    }

    public boolean hasConstraint(ConstraintType type){
        return constraints.stream().anyMatch(c -> c.getType().equals(type));
    }
}
