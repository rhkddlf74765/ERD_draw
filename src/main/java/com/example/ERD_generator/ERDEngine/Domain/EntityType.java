package com.example.ERD_generator.ERDEngine.Domain;

import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.*;

@Entity
@Table(name = "entity_element")
@DiscriminatorValue("ENTITY")
@Getter @Setter
public class EntityType extends SchemaElement {

    /**
     * 1 : N 관계 매핑. Attribute가 삭제되면 DB에서도 삭제되도록 orphanRemoval 설정한다.
     * <br>EntityType, RelationshipType 둘 다 attribute를 가지므로 attribute에 대해서는 FK를 설정하지 않도록 하여
     * 두 테이블에 대해 owner_id가 참조할 수 있도록 한다.
     */
    @OneToMany(fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "owner_id", foreignKey = @ForeignKey(ConstraintMode.NO_CONSTRAINT))
    private final List<Attribute> attributes = new ArrayList<>();

    public EntityType() {}

    public EntityType(String name, Long workspaceId) {
        super(name, EntryType.ENTITY, workspaceId);
    }

    @Override
    public <R> R accept(SchemaElementVisitor<R> visitor) {
        return visitor.visitEntity(this);
    }

    /**
     * EntityType에 Attribute를 추가한다.
     * Attribute가 이미 다른 EntityType에 속해있었다면 owner_id를 자동으로 새로운 EntityType의 ID로 덮어씌운다.
     * @param newAttr 추가하고자 하는 속성
     * @throws IllegalArgumentException 속성 이름 중복 방지
     */
    public void addAttribute(Attribute newAttr){

        // check if attribute is already in Entity
        if (isNameDuplicate(newAttr.getName())){
            throw new IllegalArgumentException("attribute already exists in the EntityType : " + getName());
        }

        attributes.add(newAttr);
    }

    public Attribute getAttribute(Long attrId){
        return attributes.stream()
                .filter(attr -> attr.getId().equals(attrId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Attribute not found in EntityType"));
    }

    public Attribute getAttributeByName(String name) {
        return attributes.stream()
                .filter(attr -> attr.getName().equals(name))
                .findFirst()
                .orElse(null);
    }

    /**
     * 속해있던 Attribute를 삭제한다.
     * @param oldAttr 삭제하고자 하는 속성
     * @throws IllegalArgumentException 입력받은 attribute가 null일 경우 발생
     */
    public boolean deleteAttribute(Attribute oldAttr){

        if (oldAttr == null){
            throw new IllegalArgumentException("attribute cannot be null");
        }

        return attributes.remove(oldAttr);
    }


    private boolean isNameDuplicate(String attrName){
        for (int i = 0; i < attributes.size(); i++){
            Attribute attr = attributes.get(i);
            if (attr.getName().equals(attrName)){
                return true;
            }
        }
        return false;
    }

    @Override
    public String toString() {
        return "EntityType{" +
                "id=" + id +
                ", attributes=" + attributes +
                '}';
    }
}
