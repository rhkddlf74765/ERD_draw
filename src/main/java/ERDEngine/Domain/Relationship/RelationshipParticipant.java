package ERDEngine.Domain.Relationship;

import ERDEngine.Domain.EntityType;
import common.type.Cardinality;
import common.type.Participation;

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
