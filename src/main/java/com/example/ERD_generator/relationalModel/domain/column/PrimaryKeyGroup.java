package com.example.ERD_generator.relationalModel.domain.column;

import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import jakarta.persistence.*;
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
        name = "primary_key_group",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_primary_key_group_table", columnNames = {"table_id"})
        }
)
@DiscriminatorValue("PRIMARY_KEY")
public class PrimaryKeyGroup extends AbstractColumnGroup{

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "table_id", unique = true)
    private SchemaTable ownerTable;

    @OneToMany(mappedBy = "group", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    private List<PrimaryKeyColumnMember> members = new ArrayList<>();

    public PrimaryKeyGroup(String groupName) {
        super(groupName);
    }

    public void attachToTable(SchemaTable table) {
        this.ownerTable = table;
        validateAllMemberColumnsBelongTo(table);
    }

    public void addColumn(SchemaColumn column) {
        validateColumnOwnership(column);

        if (containsColumn(column)) {
            throw new IllegalArgumentException("Column is already in this PK group: " + column.getName());
        }

        members.add(new PrimaryKeyColumnMember(this, column, members.size()));
    }

    public void removeColumn(SchemaColumn column) {
        members.removeIf(member -> Objects.equals(member.getColumn(), column));
        reindex();
    }

    private void validateColumnOwnership(SchemaColumn column) {
        if (ownerTable != null && !Objects.equals(column.getOwnerTable(), ownerTable)) {
            throw new IllegalArgumentException("A PK group can only hold columns of one table.");
        }
    }

    private void validateAllMemberColumnsBelongTo(SchemaTable table) {
        boolean invalid = members.stream()
                .map(PrimaryKeyColumnMember::getColumn)
                .anyMatch(column -> !Objects.equals(column.getOwnerTable(), table));

        if (invalid) {
            throw new IllegalArgumentException("The PK group holds a column of another table.");
        }
    }

    private void reindex() {
        for (int i = 0; i < members.size(); i++) {
            members.get(i).changePosition(i);
        }
    }

    public boolean containsColumn(SchemaColumn column) {
        return members.stream().anyMatch(member -> Objects.equals(member.getColumn(), column));
    }
}
