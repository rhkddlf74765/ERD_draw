package com.example.ERD_generator.ERDEngine.Domain.attribute;

import com.example.ERD_generator.ERDEngine.Domain.Constraints.Constraint;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElementVisitor;
import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import com.example.ERD_generator.common.type.ConstraintType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter @Setter
@Entity
@Table(name = "attribute_element")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
/**
 * DiscriminatorValue를 ATTRIBUTE로 설정해도 하위 세부 클래스에서 해당 어노테이션을 사용하기 때문에
 * ATTRIBUTE로 저장되지는 않는다
 *
 * 나중에 리팩토링 시 삭제 고려
 */
@DiscriminatorValue("ATTRIBUTE")
@DiscriminatorColumn(name = "attribute_kind")
/**
 * Schema를 구성하는 Attribute이며 세부 속성 타입에 따라 나눌 수 있다.
 * <br>Single table 전략으로 한 테이블에 모든 속성들을 저장한다.
 */
public abstract class Attribute extends SchemaElement {

    @Enumerated(EnumType.STRING)
    @Column(name = "kind", nullable = false)
    protected AttributeKind kind;

    /**
     * [자기 참조]
     * Composite Attribute를 지원하기 위해 필요하다.
     * Composite Attribute가 아닌 속성들의 부모 속성을 가리킨다.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_attribute_id")
    private Attribute parentAttribute;

    /**
     * [자기 참조]
     * Composite Attribute의 자식 속성들을 의미한다.
     * 부모 속성이 제거되면 자식 속성들도 cascade로 삭제된다.
     */
    @OneToMany(mappedBy = "parentAttribute", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Attribute> childAttributes = new ArrayList<>();

    public Attribute() {}

    public Attribute(String name, Long workspaceId, AttributeKind kind) {
        super(name, EntryType.ATTRIBUTE, workspaceId);
        this.kind = kind;
    }

    public boolean hasPrimaryKeyConstraint() {
        return false;
    }

    protected final boolean containsPrimaryKeyConstraint(
            List<Constraint> constraints
    ) {
        if (constraints == null) {
            return false;
        }

        return constraints.stream()
                .anyMatch(constraint ->
                        constraint.getType() == ConstraintType.PRIMARY_KEY
                );
    }

    @Override
    public <R> R accept(SchemaElementVisitor<R> visitor) {
        return visitor.visitAttribute(this);
    }

    /**
     * Composite Attribute가 자식 속성을 추가한다.
     * @param child: 추가하고자 하는 자식 속성
     */
    public void addChild(Attribute child) {
        // 자식의 부모 설정
        child.setParentAttribute(this);
        // 부모의 리스트에 자식 추가
        childAttributes.add(child);
    }

    /**
     * Composite Attribute가 자식 속성을 제거한다./
     * @param child: 삭제하고자 하는 자식 속성
     */
    public void removeChild(Attribute child) {
        // 자식의 부모를 제거
        child.setParentAttribute(null);
        // 부모의 리스트에 자식 삭제
        childAttributes.remove(child);
    }

    @Override
    public String toString() {
        return "Attribute{" +
                "kind=" + kind +
                ", parentAttribute=" + parentAttribute +
                ", childAttributes=" + childAttributes +
                ", name='" + name + '\'' +
                ", entryType=" + entryType +
                '}';
    }
}
