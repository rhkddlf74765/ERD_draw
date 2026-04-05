package com.example.ERD_generator.ERDEngine.Domain.Constraints;

import com.example.ERD_generator.common.type.ConstraintType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Entity
@Table(name = "attribute_constraint")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "constraint_category")
@Getter @Setter
/**
 * Attribute와 RelationalColumn에 속하는 제약조건을 의미한다.
 * <br>제약 조건의 타입에 따라 세 개의 하위 클래스로 나뉘고 Single table로 한 테이블에 모두 저장한다.
 */
public abstract class Constraint {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "constraint_type", nullable = false)
    private ConstraintType type;

    protected Constraint() {}
    protected Constraint(ConstraintType type) {
        this.type = type;
    }

    public abstract String getValue();

    @Override
    public String toString() {
        return "Constraint{" +
                "id=" + id +
                ", type=" + type +
                '}';
    }
}
