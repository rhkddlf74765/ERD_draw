package com.example.ERD_generator.relationalModel.domain.column;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter @Setter
@NoArgsConstructor
@Entity
@Table(name = "column_group")
@Inheritance(strategy = InheritanceType.JOINED)
@DiscriminatorColumn(name = "group_type", discriminatorType = DiscriminatorType.STRING)
public abstract class AbstractColumnGroup {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "group_name", nullable = false, length = 100)
    private String groupName;

    protected AbstractColumnGroup(String groupName) {
        this.groupName = groupName;
    }
}
