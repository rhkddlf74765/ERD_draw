package com.example.ERD_generator.relationalModel.domain;

import com.example.ERD_generator.common.type.ConstraintType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.*;

@Setter @Getter
@NoArgsConstructor
@Entity
@Table(name = "schema_table")
public class SchemaTable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "table_name", nullable = false)
    private String tableName;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "table_id") // 컬럼들과의 연결
    private List<SchemaColumn> columns = new ArrayList<>();

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "table_id")
    private List<ConstraintBundle> constraintBundles = new ArrayList<>();

    public SchemaTable(String tableName, Long userId) {
        this.tableName = tableName;
        this.userId = userId;
    }

    public void addColumn(SchemaColumn column){

        if (columns.stream().anyMatch(c -> c.getName().equals(column.getName()))) {
            throw new IllegalArgumentException("Duplicate column name: " + column.getName());
        }


        columns.add(column);

        if (column.hasConstraint(ConstraintType.PRIMARY_KEY)) {
            // 1. 기존 PK 번들이 있는지 확인
            Optional<ConstraintBundle> existingPkBundle = constraintBundles.stream()
                    .filter(cb -> cb.hasType(ConstraintType.PRIMARY_KEY))
                    .findFirst();

            if (existingPkBundle.isPresent()) {
                // 2. 존재하면 해당 번들에 컬럼 추가 (복합 PK 구성)
                ConstraintBundle pkBundle = existingPkBundle.get();
                int nextPosition = pkBundle.getConstraintColumns().size();
                pkBundle.getConstraintColumns().add(new ConstraintColumn(column, nextPosition));
            } else {
                // 3. 존재하지 않으면 새로 생성
                ConstraintBundle pkBundle = new ConstraintBundle("PK_" + this.tableName,
                        new ArrayList<>(List.of(new ConstraintColumn(column, 0))));
                pkBundle.addType(ConstraintType.PRIMARY_KEY);
                addTableConstraint(pkBundle);
            }
        }

    }

    public void removeColumn(SchemaColumn columnToRemove) {

        if (!columns.contains(columnToRemove)) return;

        columns.remove(columnToRemove);

        // 해당 컬럼을 포함하는 테이블 레벨 제약조건들 수정/삭제
        Iterator<ConstraintBundle> it = constraintBundles.iterator();
        while (it.hasNext()) {
            ConstraintBundle tc = it.next();
            tc.getColumns().remove(columnToRemove);

            // 제약 조건 내에 남은 컬럼이 없거나, pk인데 컬럼이 비었으면 제약 조건 자체를 삭제
            if (tc.getColumns().isEmpty()) {
                it.remove();
            }
        }
    }

    public SchemaColumn getColumn(Long colId){

        return columns.stream()
                .filter(col -> col.getId().equals(colId))
                .findFirst()
                .orElse(null);
    }

    public List<SchemaColumn> getPrimaryKeys() {
        return constraintBundles.stream()
                .filter(tc -> tc.hasType(ConstraintType.PRIMARY_KEY))
                .findFirst()
                .map(ConstraintBundle::getColumns)
                .orElse(Collections.emptyList());
    }

    public boolean isPrimaryKey(SchemaColumn column){
        return constraintBundles.stream()
                .filter(tc -> tc.hasType(ConstraintType.PRIMARY_KEY))
                .anyMatch(tc -> tc.getColumns().contains(column));
    }

    public void addTableConstraint(ConstraintBundle constraintBundle){
        for (SchemaColumn col : constraintBundle.getColumns()) {
            if (!columns.contains(col)) {
                throw new IllegalArgumentException("테이블에 존재하지 않는 컬럼이 테이블 제약조건에 포함됨: "+col.getName());
            }
        }
        constraintBundle.setReferencedTable(this);
        constraintBundles.add(constraintBundle);
    }

}
