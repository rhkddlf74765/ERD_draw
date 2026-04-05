package com.example.ERD_generator.relationalModel.domain;

import com.example.ERD_generator.relationalModel.domain.column.SchemaColumn;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Deprecated
@Getter @Setter
@Entity
@NoArgsConstructor
@Table(name = "constraint_column")
public class ConstraintColumn {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "column_id")
    private SchemaColumn column;

    @Column(name = "position")
    private int position;

    public ConstraintColumn(SchemaColumn column, int position) {
        this.column = column;
        this.position = position;
    }

}
