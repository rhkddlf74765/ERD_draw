package com.example.ERD_generator.relationalModel.domain;

import com.example.ERD_generator.common.type.ConstraintType;
import com.example.ERD_generator.relationalModel.domain.column.*;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.*;
import java.util.stream.Collectors;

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

    /*
        모든 실제 컬럼이 저장된다.
        테이블 입장에서 보면 FK 컬럼이든 복합 UNIQUE이든 복합 PK이든 전부 테이블 내부에서 컬럼이 정의된 상태에서
        테이블 제약조건으로 그룹화되기 때문에 결국 모든 컬럼들은 하나의 저장소에 등록되어야 한다.
     */
    @OneToMany(mappedBy = "ownerTable", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<SchemaColumn> columns = new ArrayList<>();

    /*
        #################################################################################################
        #################################################################################################
        어떤 컬럼들이 어떤 제약/역할에 참여하는지를 표현하는 그룹들
        각 그룹에 어떤 제약 조건이 걸려있고 각 컬럼들이 그룹에서 어떤 순서를 가지는지를 나타낸다.
        테이블 제약조건을 나타낸다.
     */
    @OneToMany(mappedBy = "ownerTable", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CompositeColumnGroup> compositeColumnGroups = new ArrayList<>();

    @OneToMany(mappedBy = "ownerTable", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ForeignKeyColumnGroup> foreignKeyColumnGroups = new ArrayList<>();

    @OneToOne(mappedBy = "ownerTable", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private PrimaryKeyGroup primaryKeyGroup;
    /*
        #################################################################################################
        #################################################################################################
     */

    public SchemaTable(String tableName, Long userId) {
        this.tableName = tableName;
        this.userId = userId;
    }

    public void addColumn(SchemaColumn column) {
        validateDuplicateColumnName(column.getName());
        column.attachToTable(this);
        columns.add(column);
    }

    public void removeColumn(SchemaColumn column) {
        if (isColumnUsedInAnyGroup(column)) {
            throw new IllegalStateException("그룹에서 사용 중인 컬럼은 먼저 그룹에서 제거해야 합니다: " + column.getName());
        }
        columns.remove(column);
        column.detachFromTable();
    }

    public void addCompositeColumnGroup(CompositeColumnGroup group) {
        group.attachToTable(this);
        compositeColumnGroups.add(group);
    }

    public void addForeignKeyColumnGroup(ForeignKeyColumnGroup group) {
        group.attachToTable(this);
        foreignKeyColumnGroups.add(group);
    }

    public void setPrimaryKeyGroup(PrimaryKeyGroup primaryKeyGroup) {
        primaryKeyGroup.attachToTable(this);
        this.primaryKeyGroup = primaryKeyGroup;
    }

    public boolean hasPrimaryKey() {
        return primaryKeyGroup != null
                && !primaryKeyGroup.getMembers().isEmpty();
    }

    public List<SchemaColumn> getPrimaryKeys() {
        if (!hasPrimaryKey()) {
            return Collections.emptyList();
        }

        return primaryKeyGroup.getMembers().stream()
                .sorted(Comparator.comparingInt(PrimaryKeyColumnMember::getPosition))
                .map(PrimaryKeyColumnMember::getColumn)
                .toList();
    }

    public SchemaColumn getColumn(Long columnId) {
        return columns.stream()
                .filter(c -> Objects.equals(c.getId(), columnId))
                .findFirst()
                .orElse(null);
    }

    public SchemaColumn getColumnByName(String columnName) {
        return columns.stream()
                .filter(c -> c.getName().equals(columnName))
                .findFirst()
                .orElse(null);
    }

    /**
     * "그냥 단일 컬럼"을 보고 싶다면 이렇게 파생해서 쓰면 된다.
     * PK/FK는 컬럼의 역할이지 별도 물리 컬럼이 아니므로 제외하지 않는다.
     * 여기서는 composite group에 속하지 않은 컬럼만 standalone으로 본다.
     */
    public List<SchemaColumn> getStandaloneColumns() {
        Set<Long> compositeMemberColumnIds = compositeColumnGroups.stream()
                .flatMap(group -> group.getMembers().stream())
                .map(member -> member.getColumn().getId())
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        return columns.stream()
                .filter(column -> !compositeMemberColumnIds.contains(column.getId()))
                .toList();
    }

    public boolean isColumnUsedInAnyGroup(SchemaColumn column) {
        return isColumnUsedInCompositeGroup(column)
                || isColumnUsedInPrimaryKey(column)
                || isColumnUsedInForeignKey(column);
    }

    private boolean isColumnUsedInCompositeGroup(SchemaColumn column) {
        return compositeColumnGroups.stream()
                .flatMap(group -> group.getMembers().stream())
                .anyMatch(member -> Objects.equals(member.getColumn(), column));
    }

    private boolean isColumnUsedInPrimaryKey(SchemaColumn column) {
        if (primaryKeyGroup == null) {
            return false;
        }
        return primaryKeyGroup.getMembers().stream()
                .anyMatch(member -> Objects.equals(member.getColumn(), column));
    }

    private boolean isColumnUsedInForeignKey(SchemaColumn column) {
        return foreignKeyColumnGroups.stream()
                .flatMap(group -> group.getMembers().stream())
                .anyMatch(member ->
                        Objects.equals(member.getLocalColumn(), column)
                                || Objects.equals(member.getReferencedColumn(), column)
                );
    }

    private void validateDuplicateColumnName(String columnName) {
        boolean duplicated = columns.stream()
                .anyMatch(column -> column.getName().equals(columnName));

        if (duplicated) {
            throw new IllegalArgumentException("같은 테이블 내 컬럼명 중복: " + columnName);
        }
    }
}
