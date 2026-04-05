package com.example.ERD_generator.relationalModel.domain;


import com.example.ERD_generator.common.type.ConstraintType;
import com.example.ERD_generator.relationalModel.domain.column.SchemaColumn;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Deprecated
@Getter @Setter
@Entity
@NoArgsConstructor
@Table(name = "table_constraint")
public class ConstraintBundle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "referenced_table_id")
    private SchemaTable referencedTable;

    @Column(name = "constraint_name")
    private String name;

//    @Enumerated(EnumType.STRING)
//    @Column(name = "constraint_type")
//    private ConstraintType type;

    // 복합 pk이면서 복합 fk 또는 복합 유니크이면서 복합 fk일 수도 있으므로 타입은 여러 개 저장할 수 있도록 한다.
    /*
        <Refactoring 대상>
        그저 ConstraintType으로만 저장하면 만약 복합 FK일 경우 이 그룹이 어느 테이블을 참조하고 있는지에 관해 알기 위해서 모든
        속성들의 제약조건을 찾아다니면서 동일하게 참조하는 하나의 테이블을 찾을 때까지 조회해야 하므로 ConstraintType이 아니라 Constraint를
        Set로 저장하는 것이 좋아보임
     */
    @ElementCollection(targetClass = ConstraintType.class)
    @Enumerated(EnumType.STRING)
    @CollectionTable(name = "constraint_roles", joinColumns = @JoinColumn(name = "constraint_id"))
    @Column(name = "role")
    private Set<ConstraintType> types = new HashSet<>();

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "constraint_id")
    @OrderBy("position ASC")
    private List<ConstraintColumn> constraintColumns = new ArrayList<>();

    public List<SchemaColumn> getColumns() {
        return constraintColumns.stream()
                .map(ConstraintColumn::getColumn)
                .collect(Collectors.toList());
    }

    public ConstraintBundle(String name, List<ConstraintColumn> constraintColumns) {
        this.name = name;
        this.constraintColumns = new ArrayList<>(constraintColumns);
    }

    public void addType(ConstraintType type) {
        types.add(type);
    }

    public void removeType(ConstraintType type) {
        types.remove(type);
    }

    public boolean hasType(ConstraintType type) {
        return types.contains(type);
    }
}
