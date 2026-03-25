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
import java.util.Objects;


@Getter @Setter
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

    public SchemaColumn(String name, AttributeType type) {
        this.name = name;
        this.type = type;
    }

    public void addConstraint(Constraint constraint) {
        constraints.removeIf(c -> c.getType() == constraint.getType());
        constraints.add(constraint);
    }

    public void removeConstraint(Constraint constraint) {
        constraints.removeIf(c -> c.getType() == constraint.getType());
    }

    public boolean hasConstraint(ConstraintType type){
        return constraints.stream().anyMatch(c -> c.getType().equals(type));
    }

    public Constraint getConstraint(ConstraintType type){
        return constraints.stream().filter(c -> c.getType().equals(type)).findFirst().orElse(null);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SchemaColumn that)) return false;
        return Objects.equals(name, that.name);
    }
}
