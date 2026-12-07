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
        name = "composite_column_group"
)
@DiscriminatorValue("COMPOSITE")
public class CompositeColumnGroup extends AbstractColumnGroup{

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "table_id", nullable = false)
    private SchemaTable ownerTable;

    @OneToMany(mappedBy = "group", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    private List<CompositeColumnMember> members = new ArrayList<>();

    public CompositeColumnGroup(String groupName) {
        super(groupName);
    }

    public void attachToTable(SchemaTable table) {
        this.ownerTable = table;
        validateAllMemberColumnsBelongTo(table);
    }

    public void addColumn(SchemaColumn column) {
        validateColumnOwnership(column);

        boolean alreadyExists = members.stream()
                .anyMatch(member -> Objects.equals(member.getColumn(), column));

        if (alreadyExists) {
            throw new IllegalArgumentException("Column is already in this composite column group: " + column.getName());
        }

        members.add(new CompositeColumnMember(this, column, members.size()));
    }

    public void removeColumn(SchemaColumn column) {
        members.removeIf(member -> Objects.equals(member.getColumn(), column));
        reindex();
    }

    private void validateColumnOwnership(SchemaColumn column) {
        if (ownerTable != null && !Objects.equals(column.getOwnerTable(), ownerTable)) {
            throw new IllegalArgumentException("A composite column group can only hold columns of one table.");
        }
    }

    private void validateAllMemberColumnsBelongTo(SchemaTable table) {
        boolean invalid = members.stream()
                .map(CompositeColumnMember::getColumn)
                .anyMatch(column -> !Objects.equals(column.getOwnerTable(), table));

        if (invalid) {
            throw new IllegalArgumentException("The composite column group holds a column of another table.");
        }
    }

    private void reindex() {
        for (int i = 0; i < members.size(); i++) {
            members.get(i).changePosition(i);
        }
    }

}
