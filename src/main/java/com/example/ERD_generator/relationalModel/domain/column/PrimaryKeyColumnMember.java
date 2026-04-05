package com.example.ERD_generator.relationalModel.domain.column;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter @Setter
@NoArgsConstructor
@Entity
@Table(
        name = "primary_key_column_member",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_pk_member_group_position",
                        columnNames = {"group_id", "position_in_group"}
                ),
                @UniqueConstraint(
                        name = "uk_pk_member_group_column",
                        columnNames = {"group_id", "column_id"}
                )
        }
)
public class PrimaryKeyColumnMember {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "group_id", nullable = false)
    private PrimaryKeyGroup group;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "column_id", nullable = false)
    private SchemaColumn column;

    @Column(name = "position_in_group", nullable = false)
    private int position;

    public PrimaryKeyColumnMember(PrimaryKeyGroup group, SchemaColumn column, int position) {
        this.group = group;
        this.column = column;
        this.position = position;
    }

    public void changePosition(int position) {
        this.position = position;
    }
}
