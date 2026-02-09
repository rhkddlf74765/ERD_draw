package com.example.ERD_generator.ERDEngine.Domain.Relationship;

import com.example.ERD_generator.ERDEngine.Domain.Attribute;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.common.type.Cardinality;
import com.example.ERD_generator.common.type.Participation;
import jakarta.persistence.*;

import java.util.*;

@Entity
@Table(name = "relation_element")
@PrimaryKeyJoinColumn(name = "id")
public class RelationshipType extends SchemaElement {

    @Enumerated(EnumType.STRING)
    @Column(name = "mapping_type")
    private RelationMappingType mappingType;

    // 관계에 참여하는 엔티티들
    @OneToMany(mappedBy = "relationship", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<RelationshipParticipant> dominants = new ArrayList<>();
    private RelationshipParticipant subordinate;

    private List<Attribute> attributes = new ArrayList<>();


    public RelationshipType(String name){
        super(name);
    }

    // update mapping type and verify dominant and subordinate
    public void updateMappingType(){
        int totalParticipants = dominants.size() + (subordinate != null ? 1 : 0);

        // N-ary
        if (totalParticipants > 2){
            mappingType = RelationMappingType.N_ARY;
            return;
        }

        if (totalParticipants == 2 && subordinate != null && !dominants.isEmpty()){
            RelationshipParticipant dominant = dominants.get(0);

            boolean isdominantMany = dominant.getCardinality() == Cardinality.MANY;
            boolean issubordinateMany = subordinate.getCardinality() == Cardinality.MANY;

            if (isdominantMany && issubordinateMany){
                mappingType = RelationMappingType.MANY_TO_MANY;
            }
            else if (isdominantMany || issubordinateMany){
                mappingType = RelationMappingType.ONE_TO_MANY;
                if (isdominantMany){
                    RelationshipParticipant temp = subordinate;
                    subordinate = dominant;
                    dominants.removeFirst();
                    dominants.addFirst(temp);
                }
            }
            else {
                mappingType = RelationMappingType.ONE_TO_ONE;
                if (!dominant.getParticipation().equals(subordinate.getParticipation())){
                    if (dominant.getParticipation().equals(Participation.TOTAL)){
                        RelationshipParticipant temp = subordinate;
                        subordinate = dominant;
                        dominants.removeFirst();
                        dominants.addFirst(temp);
                    }
                }
            }
            return;
        }
        throw new IllegalArgumentException("Can't update mapping type");
    }

    public void addAttribute(Attribute attr){
        if (isNameDuplicate(attr.getName())){
            throw new IllegalArgumentException("Duplicate attribute name");
        }

        attributes.add(attr);
    }

    public void deleteAttribute(UUID attrId){
        Attribute attr = getAttribute(attrId);
        if (attr == null) {
            throw new IllegalArgumentException("attribute not found");
        }

        attributes.remove(attr);
    }

    private Attribute getAttribute(UUID attrId){
        for (int i = 0; i < attributes.size(); i++){
            Attribute attr = attributes.get(i);
            if (attr.getId().equals(attrId)){}
                return attr;
        }
        return null;
    }

    public List<Attribute> getAllAttributes() {
        return attributes;
    }

    public void setParticipants(List<RelationshipParticipant> dominants,
                                RelationshipParticipant subordinate) {
        this.dominants = new ArrayList<>(dominants); // 방어적 복사
        this.subordinate = subordinate;

        // 모든 데이터 세팅이 끝난 후 단 한 번만 호출
        updateMappingType();
    }

    public List<RelationshipParticipant> getDominants(){
        return dominants;
    }

    public RelationshipParticipant getSubordinate(){
        return subordinate;
    }

    public RelationMappingType getMappingType() {
        return mappingType;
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

    public Set<UUID> getAllParticipantsId(){
        Set<UUID> ids = new HashSet<>();
        dominants.forEach(d -> ids.add(d.getEntity().getId()));
        if (subordinate != null) ids.add(subordinate.getEntity().getId());
        return ids;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("RelationshipType [name=");
        sb.append(name);
        sb.append(", dominant=");
        sb.append(dominants);
        sb.append(", subordinate=");
        sb.append(subordinate);
        sb.append(", attributes=");
        sb.append(attributes);
        sb.append("]");
        return sb.toString();
    }
}
