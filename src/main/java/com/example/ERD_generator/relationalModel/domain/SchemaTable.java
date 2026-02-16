package com.example.ERD_generator.relationalModel.domain;

import com.example.ERD_generator.common.type.ConstraintType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Setter
@Getter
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
    private List<SchemaColumn> schemaColumns = new ArrayList<>();

    @ElementCollection
    @CollectionTable(
            name = "table_pks",
            joinColumns = @JoinColumn(name = "table_id")
    )
    @Column(name = "column_id")
    private List<Long> primaryKeys;


    public SchemaTable(String tableName, Long userId) {
        this.tableName = tableName;
        this.userId = userId;
    }

    public void addColumn(SchemaColumn schemaColumn){

        if (isNameDuplicated(schemaColumn.getName())) {throw new IllegalArgumentException("Column already exists");}

        if (schemaColumn.hasConstraint(ConstraintType.PRIMARY_KEY)) {
            addPk(schemaColumn.getId());
        }

        schemaColumns.add(schemaColumn);
    }

    public void removeColumn(Long columnId) {
//        if (col.hasConstraint(ConstraintType.PRIMARY_KEY)){removePk(columnId);}
        SchemaColumn col = getColumn(columnId);

        if (col == null) {throw new IllegalArgumentException("Column does not exist");}

        if (col.hasConstraint(ConstraintType.PRIMARY_KEY)) {
            removePk(columnId);
        }

        schemaColumns.remove(col);
    }

    public SchemaColumn getColumn(Long colId){

        return schemaColumns.stream()
                .filter(col -> col.getId().equals(colId))
                .findFirst()
                .orElse(null);
    }

    private boolean isNameDuplicated(String name){
        return schemaColumns.stream().anyMatch(c -> c.getName().equals(name));
    }

    public void addPk(Long columnId){
        if (primaryKeys.contains(columnId)) {
            throw new IllegalArgumentException("Primary key already exists");
        }
        primaryKeys.add(columnId);
    }

    public void removePk(Long columnId){
        primaryKeys.remove(columnId);
    }
}
