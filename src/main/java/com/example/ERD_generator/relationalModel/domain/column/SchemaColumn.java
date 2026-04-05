package com.example.ERD_generator.relationalModel.domain.column;

import com.example.ERD_generator.ERDEngine.Domain.Constraints.Constraint;
import com.example.ERD_generator.common.type.AttributeType;
import com.example.ERD_generator.common.type.ConstraintType;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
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
@Table(
        name = "schema_column",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_schema_column_table_name",
                        columnNames = {"table_id", "column_name"}
                )}
)
public class SchemaColumn {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "column_name")
    private String name;

    @Column(name = "type", nullable = false)
    @Enumerated(EnumType.STRING)
    private AttributeType type;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "table_id", nullable = false)
    private SchemaTable ownerTable;

    @OneToMany(cascade = CascadeType.ALL)
    @JoinColumn(name = "column_id")
    private List<Constraint> constraints = new ArrayList<>();

    public SchemaColumn(String name, AttributeType type) {
        this.name = name;
        this.type = type;
    }

    public void attachToTable(SchemaTable table) {
        this.ownerTable = table;
    }

    public void detachFromTable() {
        this.ownerTable = null;
    }

    public void addConstraint(Constraint constraint) {
        constraints.removeIf(c -> c.getType() == constraint.getType());
        constraints.add(constraint);
    }

    public void removeConstraint(ConstraintType type) {
        constraints.removeIf(c -> c.getType() == type);
    }

    public boolean hasConstraint(ConstraintType type) {
        return constraints.stream().anyMatch(c -> c.getType() == type);
    }

    public Constraint getConstraint(ConstraintType type) {
        return constraints.stream()
                .filter(c -> c.getType() == type)
                .findFirst()
                .orElse(null);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SchemaColumn that)) return false;
        return Objects.equals(name, that.name);
    }
}
