package com.example.ERD_generator.ERDEngine.Domain.Relationship;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.common.type.Cardinality;
import com.example.ERD_generator.common.type.Participation;

public class RelationshipParticipant {


    private Cardinality cardinality;
    private Participation participation;
    private EntityType entity;

    public RelationshipParticipant(Cardinality cardinality, EntityType entity, Participation participation) {
        this.cardinality = cardinality;
        this.entity = entity;
        this.participation = participation;
    }

    public Participation getParticipation() {
        return participation;
    }

    public Cardinality getCardinality() {
        return cardinality;
    }

    public void setCardinality(String cardinality) {
        this.cardinality = Cardinality.fromString(cardinality);
    }

    public EntityType getEntity() {
        return entity;
    }

    public void setEntity(EntityType entity) {
        this.entity = entity;
    }
}
