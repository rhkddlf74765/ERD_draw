package com.example.ERD_generator.ERDEngine.Domain.Relationship;

import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElementVisitor;
import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import com.example.ERD_generator.common.type.Cardinality;
import com.example.ERD_generator.common.type.Participation;
import com.example.ERD_generator.common.type.RelationRoleType;
import com.example.ERD_generator.exception.BusinessException;
import com.example.ERD_generator.exception.ErrorCode;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.*;
import java.util.stream.Collectors;

@Entity
@Table(name = "relation_element")
@DiscriminatorValue("RELATIONSHIP")
@Getter @Setter
public class RelationshipType extends SchemaElement {

    @Enumerated(EnumType.STRING)
    @Column(name = "mapping_type")
    private RelationMappingType mappingType;

    // 관계에 참여하는 엔티티들
    // 참여자는 입력 순서대로 저장되어 id가 입력 순서와 같다. 다시 읽을 때도 입력 순서가 되도록 id로 정렬한다.
    // 1:1 관계의 주인 결정, N항 관계의 PK 결정처럼 순서에 기대는 규칙이 있다.
    @OneToMany(mappedBy = "relationship", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<RelationshipParticipant> participants;

    /**
     * EntityType에도 Attribute가 들어갈 수 있으므로 JPA가 FK로 설정하지 않도록 한다.
     */
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "owner_id", foreignKey = @ForeignKey(ConstraintMode.NO_CONSTRAINT))
    private List<Attribute> attributes = new ArrayList<>();


    public RelationshipType() {}

    public RelationshipType(String name, Long workspaceId){
        super(name, EntryType.RELATIONSHIP, workspaceId);
    }

    @Override
    public <R> R accept(SchemaElementVisitor<R> visitor) {
        return visitor.visitRelationship(this);
    }

    // update mapping type and verify dominant and subordinate
    public void updateMappingType(){


        if (participants == null || participants.size() < 2){
            throw new IllegalArgumentException("A relationship needs at least two participants");
        }

        int totalParticipants = participants.size();

        // N-ary
        if (totalParticipants > 2){
            mappingType = RelationMappingType.N_ARY;
            participants.forEach(p -> p.setRoleType(RelationRoleType.DOMINANT));
            return;
        }


        RelationshipParticipant p1 = participants.get(0);
        RelationshipParticipant p2 = participants.get(1);

        boolean isP1Many = p1.getCardinality() == Cardinality.MANY;
        boolean isP2Many = p2.getCardinality() == Cardinality.MANY;

        if (isP1Many && isP2Many){
            // N:M 관계
            mappingType = RelationMappingType.MANY_TO_MANY;

            // 두 참여자 모두 dominant를 가지도록 설정
            p1.setRoleType(RelationRoleType.DOMINANT);
            p2.setRoleType(RelationRoleType.DOMINANT);
        }
        else if (isP1Many || isP2Many){
            // 1:N 관계
            mappingType = RelationMappingType.ONE_TO_MANY;

            // Many 쪽이 Subordinate(FK를 가짐)가 되도록 설정
            if (isP1Many){
                p1.setRoleType(RelationRoleType.SUBORDINATE);
                p2.setRoleType(RelationRoleType.DOMINANT);
            }
            else {
                p1.setRoleType(RelationRoleType.DOMINANT);
                p2.setRoleType(RelationRoleType.SUBORDINATE);
            }
        }
        else {
            // 1:1 관계
            mappingType = RelationMappingType.ONE_TO_ONE;

            // 참여 제약 조건(Total/Partial)에 따라 주인을 결정
            if (!p1.getParticipation().equals(p2.getParticipation())){
                if (p1.getParticipation().equals(Participation.TOTAL)){
                    p2.setRoleType(RelationRoleType.SUBORDINATE);
                    p1.setRoleType(RelationRoleType.DOMINANT);
                }
                else {
                    p2.setRoleType(RelationRoleType.DOMINANT);
                    p1.setRoleType(RelationRoleType.SUBORDINATE);
                }
            }
            else {
                // 둘 다 같으면 기본적으로 첫 번째를 주인으로 설정
                p1.setRoleType(RelationRoleType.DOMINANT);
                p2.setRoleType(RelationRoleType.SUBORDINATE);
            }
        }
    }

    //
    // 속성 관련 메서드
    //
    public void addAttribute(Attribute attr){
        if (isNameDuplicate(attr.getName())){
            throw new BusinessException(
                    "attribute already exists in the RelationshipType : " + getName(),
                    ErrorCode.DUPLICATE_ATTRIBUTE_NAME
            );
        }

        attributes.add(attr);
    }

    public boolean deleteAttribute(Attribute attr){
        if (attr == null) {
            throw new IllegalArgumentException("attribute not found");
        }

        return attributes.remove(attr);
    }

    //
    // 참여자 관련 메서드
    //
    /**
     * 관계의 참여자를 새 목록으로 바꾸고 매핑 타입을 다시 정한다.
     * 참여자 컬렉션은 orphanRemoval이라 컬렉션 객체를 새로 갈아 끼우면 Hibernate가 저장된 관계에서 예외를 낸다.
     * 그래서 처음 정할 때만 컬렉션을 만들고, 그 뒤에는 기존 컬렉션을 비우고 다시 채운다(빠진 참여자는 고아로 지워진다).
     *
     * @param participants 참여 순서대로의 새 참여자
     * @throws IllegalArgumentException 참여자가 2명보다 적은 경우
     */
    public void setParticipants(List<RelationshipParticipant> participants) {

        if (this.participants == null) {
            this.participants = new ArrayList<>();
        } else {
            this.participants.clear();
        }
        participants.forEach(p -> p.setRelationship(this));
        this.participants.addAll(participants);
        // 모든 데이터 세팅이 끝난 후 단 한 번만 호출
        updateMappingType();
    }

    public List<RelationshipParticipant> getParticipants() {
        return participants;
    }

    public List<RelationshipParticipant> getDominants(){

        return participants.stream()
                .filter(p -> p.getRoleType().equals(RelationRoleType.DOMINANT))
                .collect(Collectors.toList());
    }

    public RelationshipParticipant getSubordinate(){

        return participants.stream()
                .filter(p -> p.getRoleType().equals(RelationRoleType.SUBORDINATE))
                .findFirst().orElse(null);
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

    public Attribute getAttributeByName(String name) {
        return attributes.stream()
                .filter(attr -> attr.getName().equals(name))
                .findFirst()
                .orElse(null);
    }


    @Override
    public String toString() {
        return "RelationshipType{" +
                "mappingType=" + mappingType +
                ", participants=" + participants +
                ", attributes=" + attributes +
                '}';
    }

    public boolean hasParticipants() {
        return participants == null || participants.isEmpty();
    }
}
