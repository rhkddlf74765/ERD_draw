package com.example.ERD_generator.ERDEngine.Domain.attribute;

import com.example.ERD_generator.ERDEngine.Domain.Constraints.Constraint;
import com.example.ERD_generator.common.type.AttributeType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
/**
 * DiscriminatorValue로 인해 schema_element에 속성이어도 ATTRIBUTE가 아닌 SingleAttribute로 저장된다.
 */
@DiscriminatorValue("SingleAttribute")
@Getter @Setter
public class SingleAttribute extends Attribute {

    @Enumerated(EnumType.STRING)
    @Column(name = "data_type", nullable = false)
    private AttributeType dataType;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "attribute_id")
    private List<Constraint> constraints = new ArrayList<>();

    public SingleAttribute() {}

    /**
     * SingleValued 종류의 Attribute 객체를 생성하는 생성자
     * <p>Constraint는 생성자로 주입받을 수 없고 반드시 setter를 이용해서만 저장될 수 있다.</p>
     * @param name
     * @param userId
     * @param type
     */
    public SingleAttribute(String name, Long workspaceId, AttributeType type) {
        super(name, workspaceId, AttributeKind.SINGLEVALUED);
        this.dataType = type;
    }

    public void replaceConstraints(List<Constraint> nextConstraints) {
        constraints.clear();
        constraints.addAll(nextConstraints);
    }

    @Override
    public boolean hasPrimaryKeyConstraint() {
        return containsPrimaryKeyConstraint(constraints);
    }

    @Override
    public String toString() {
        return "SingleAttribute{" +
                "dataType=" + dataType +
                ", constraints=" + constraints +
                '}';
    }
}
