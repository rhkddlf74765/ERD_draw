package com.example.ERD_generator.ERDEngine.Domain.attribute;

import com.example.ERD_generator.ERDEngine.Domain.Constraints.Constraint;
import com.example.ERD_generator.common.type.AttributeType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@DiscriminatorValue("MultiValuedAttribute")
@Getter @Setter
public class MultiAttribute extends Attribute {

    @Enumerated(EnumType.STRING)
    @Column(name = "data_type", nullable = false)
    private AttributeType dataType;

    /**
     * default = {@code 0}
     */
    @Column(name = "min_count")
    int minCount = 0;

    /**
     * default = {@code 5}
     */
    @Column(name = "max_count")
    int maxCount = 5;

    /**
     * MultiValued Attribute에 부여하는 제약 조건은 단일 값들에 대해 적용된다.
     */
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "attribute_id")
    private List<Constraint> constraints = new ArrayList<>();


    public MultiAttribute() {}

    /**
     * MultiValued 종류의 Attribute 객체를 생성하는 생성자
     * <p>
     *     제약조건은 생성자로 전달될 수 없고 메서드로 인해서만 추가될 수 있다.
     * </p>
     * @param name
     * @param userId
     * @param dataType
     */
    public MultiAttribute(String name, Long workspaceId, AttributeType dataType) {
        super(name, workspaceId, AttributeKind.MULTIVALUED);
        this.dataType = dataType;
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
        return "MultiAttribute{" +
                "dataType=" + dataType +
                ", minCount=" + minCount +
                ", maxCount=" + maxCount +
                ", constraints=" + constraints +
                '}';
    }
}
