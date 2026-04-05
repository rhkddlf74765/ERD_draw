package com.example.ERD_generator.relationalModel.domain.column;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter @Setter
@NoArgsConstructor
@Entity
@Table(
        name = "foreign_key_column_member",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_fk_member_group_position",
                        columnNames = {"group_id", "position_in_group"}
                ),
                @UniqueConstraint(
                        name = "uk_fk_member_group_local_column",
                        columnNames = {"group_id", "local_column_id"}
                )
        }
)
public class ForeignKeyColumnMember {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "group_id", nullable = false)
    private ForeignKeyColumnGroup group;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "local_column_id", nullable = false)
    private SchemaColumn localColumn;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "referenced_column_id", nullable = false)
    private SchemaColumn referencedColumn;

    @Column(name = "position_in_group", nullable = false)
    private int position;

    public ForeignKeyColumnMember(
            ForeignKeyColumnGroup group,
            SchemaColumn localColumn,
            SchemaColumn referencedColumn,
            int position
    ) {
        this.group = group;
        this.localColumn = localColumn;
        this.referencedColumn = referencedColumn;
        this.position = position;
    }

    public void changePosition(int position) {
        this.position = position;
    }

}
