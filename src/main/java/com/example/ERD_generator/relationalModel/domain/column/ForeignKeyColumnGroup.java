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
        name = "foreign_key_column_group"
)
@DiscriminatorValue("FOREIGN_KEY")
public class ForeignKeyColumnGroup extends AbstractColumnGroup{

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "table_id", nullable = false)
    private SchemaTable ownerTable;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "referenced_table_id", nullable = false)
    private SchemaTable referencedTable;

    @OneToMany(mappedBy = "group", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    private List<ForeignKeyColumnMember> members = new ArrayList<>();

    public ForeignKeyColumnGroup(String groupName, SchemaTable referencedTable) {
        super(groupName);
        this.referencedTable = referencedTable;
    }

    public void attachToTable(SchemaTable table) {
        this.ownerTable = table;
        validateAllMembers();
    }

    public void changeReferencedTable(SchemaTable referencedTable) {
        this.referencedTable = referencedTable;
        validateAllMembers();
    }

    public void addColumnPair(SchemaColumn localColumn, SchemaColumn referencedColumn) {
        validatePair(localColumn, referencedColumn);

        boolean alreadyExists = members.stream()
                .anyMatch(member -> Objects.equals(member.getLocalColumn(), localColumn));

        if (alreadyExists) {
            throw new IllegalArgumentException("Local column is already in this FK group: " + localColumn.getName());
        }

        members.add(new ForeignKeyColumnMember(this, localColumn, referencedColumn, members.size()));
    }

    public void removeColumnPair(SchemaColumn localColumn) {
        members.removeIf(member -> Objects.equals(member.getLocalColumn(), localColumn));
        reindex();
    }

    private void validatePair(SchemaColumn localColumn, SchemaColumn referencedColumn) {
        if (ownerTable != null && !Objects.equals(localColumn.getOwnerTable(), ownerTable)) {
            throw new IllegalArgumentException("An FK local column must belong to the owning table.");
        }

        if (referencedTable != null && !Objects.equals(referencedColumn.getOwnerTable(), referencedTable)) {
            throw new IllegalArgumentException("An FK referenced column must belong to the referenced table.");
        }
    }

    private void validateAllMembers() {
        for (ForeignKeyColumnMember member : members) {
            validatePair(member.getLocalColumn(), member.getReferencedColumn());
        }
    }

    private void reindex() {
        for (int i = 0; i < members.size(); i++) {
            members.get(i).changePosition(i);
        }
    }

}
