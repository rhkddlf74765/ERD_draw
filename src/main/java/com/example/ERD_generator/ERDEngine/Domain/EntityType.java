package com.example.ERD_generator.ERDEngine.Domain;

import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import com.example.ERD_generator.common.type.ConstraintType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import jakarta.persistence.*;

import java.util.*;

@Entity
@Table(name = "entity_element")
@PrimaryKeyJoinColumn(name = "id")
public class EntityType extends SchemaElement {

    // 1 : N 관계 매핑. Attribute가 삭제되면 DB에서도 삭제되도록 orphanRemoval 설정
    @OneToMany(fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "owner_id")
    private final List<Attribute> attributes = new ArrayList<>();

    public EntityType() {}

    public EntityType(String name, Long userId) {
        super(name, EntryType.ENTITY, userId);
    }

    public void addAttribute(Attribute newAttr){

        // check if attribute is already in Entity
        if (isNameDuplicate(newAttr.getName())){
            throw new IllegalArgumentException("Duplicate attribute name");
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
                .orElseThrow(() -> new IllegalArgumentException("해당 이름의 속성을 찾을 수 없습니다: " + name));
    }

    public void deleteAttribute(Attribute oldAttr){

        if (oldAttr == null){
            throw new IllegalArgumentException("attribute cannot be null");
        }

        attributes.remove(oldAttr);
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


    public List<Attribute> getAttributes() {
        return attributes;
    }

    @Override
    public String toString() {
        return "EntityType{" +
                "id=" + id +
                ", attributes=" + attributes +
                '}';
    }
}
