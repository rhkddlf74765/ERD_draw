package com.example.ERD_generator.ERDEngine.Domain.Relationship;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.common.type.Cardinality;
import com.example.ERD_generator.common.type.Participation;
import com.example.ERD_generator.common.type.RelationRoleType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "relationship_participant")
@Getter @Setter
public class RelationshipParticipant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private long id;

    //
    // mapping info
    //
    @Enumerated(EnumType.STRING)
    @Column(name = "cardinality")
    private Cardinality cardinality;

    @Enumerated(EnumType.STRING)
    @Column(name = "participation")
    private Participation participation;

    @Enumerated(EnumType.STRING)
    @Column(name = "role_type")
    private RelationRoleType roleType;

    //
    // reference info
    //
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "entity_id", nullable = false)
    private EntityType entity;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "relation_id", nullable = false)
    private RelationshipType relationship;


    public RelationshipParticipant() {}

    public RelationshipParticipant(Cardinality cardinality, EntityType entity, Participation participation) {
        this.cardinality = cardinality;
        this.entity = entity;
        this.participation = participation;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public Cardinality getCardinality() {
        return cardinality;
    }

    public void setCardinality(Cardinality cardinality) {
        this.cardinality = cardinality;
    }

    public Participation getParticipation() {
        return participation;
    }

    public void setParticipation(Participation participation) {
        this.participation = participation;
    }

    public RelationRoleType getRoleType() {
        return roleType;
    }

    public void setRoleType(RelationRoleType roleType) {
        this.roleType = roleType;
    }

    public EntityType getEntity() {
        return entity;
    }

    public void setEntity(EntityType entity) {
        this.entity = entity;
    }

    public RelationshipType getRelationship() {
        return relationship;
    }

    public void setRelationship(RelationshipType relationship) {
        this.relationship = relationship;
    }
}
