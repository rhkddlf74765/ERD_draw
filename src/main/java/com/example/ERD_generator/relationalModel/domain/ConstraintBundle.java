package com.example.ERD_generator.relationalModel.domain;


import com.example.ERD_generator.common.type.ConstraintType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Getter
@Entity
@NoArgsConstructor
@Table(name = "table_constraint")
public class ConstraintBundle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "constraint_name")
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "constraint_type")
    private ConstraintType type;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "constraint_id")
    @OrderBy("position ASC")
    private List<ConstraintColumn> constraintColumns = new ArrayList<>();

    public List<SchemaColumn> getColumns() {
        return constraintColumns.stream()
                .map(ConstraintColumn::getColumn)
                .collect(Collectors.toList());
    }

    public ConstraintBundle(String name, ConstraintType type, List<ConstraintColumn> constraintColumns) {
        this.name = name;
        this.type = type;
        this.constraintColumns = new ArrayList<>(constraintColumns);
    }
}
