package ERDEngine.Service;

import ERDEngine.Domain.Attribute;
import ERDEngine.Domain.EntityType;
import ERDEngine.Domain.Constraints.Constraint;
import ERDEngine.Domain.SchemaElement;
import ERDEngine.Factory.ConstraintFactory;
import ERDEngine.Manager.EntityManager;
import ERDEngine.Manager.RelationshipManager;
import ERDEngine.Repository.SchemaElementRepository;
import application.dto.ParsedDTO.CommandDTO;
import common.type.AttributeType;
import common.type.Cardinality;
import common.type.ConstraintType;
import ERDEngine.Domain.Relationship.RelationshipParticipant;
import ERDEngine.Domain.Relationship.RelationshipType;
import common.type.Participation;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class SchemaService {

    private final EntityManager em;
    private final RelationshipManager rm;
    private final SchemaElementRepository repo;


    public SchemaService(EntityManager em, RelationshipManager rm, SchemaElementRepository repo) {
        this.em = em;
        this.rm = rm;
        this.repo = repo;
    }

    /*
        create Entity Object and return its id
     */
    public UUID createEntity(String name) {

        EntityType entity = new EntityType(name);
        repo.save(entity);
        return em.addEntity(entity);
    }
    /*
        delete Entity object and remove all invalid relationship with it
     */
    public void deleteEntity(UUID entityId) {

        em.deleteEntity(entityId);
        rm.cleanupRelationshipsForEntity(entityId);
        repo.delete(entityId);
    }

    // ===========================
    // RELATIONSHIP MANAGEMENT
    // ===========================

    public UUID createRelationship(String name, List<RelationshipParticipant> dominators,
                                   RelationshipParticipant dominant ) {

        RelationshipType relationship = new RelationshipType(name);
        relationship.setParticipants(dominators, dominant);
        repo.save(relationship);
        return rm.addRelationship(relationship);

    }

    public void deleteRelationship(UUID relId) {
        rm.deleteRelationship(relId);
        repo.delete(relId);
    }

    // ===========================
    // ATTRIBUTE MANAGEMENT
    // ===========================

    public UUID createAttribute(UUID entityId, String name, AttributeType type, List<Constraint> constraints){
        Attribute attr = new Attribute(name, type, constraints);
        EntityType entity = em.getEntity(entityId);

        if (entity == null) throw new IllegalArgumentException("Entity not found");

        entity.addAttribute(attr);
        repo.save(attr);
        return attr.getId();
    }

    public void deleteAttributeFromEntity(UUID entityId, UUID attrId) {

        EntityType entity = em.getEntity(entityId);

        if (entity == null) throw new IllegalArgumentException("Entity not found");

        entity.deleteAttribute(attrId);
        repo.delete(attrId);
    }

    // ===========================
    // CONSTRAINT MANAGEMENT
    // ===========================

    public Constraint createConstraint(ConstraintType type, List<String> param) {
        return ConstraintFactory.createConstraint(type, param);
    }

    public void deleteConstraint(UUID entityId, UUID attrId, ConstraintType type) {

        EntityType entity = em.getEntity(entityId);
        Attribute attr = entity.getAttribute(attrId);
        attr.deleteConstraint(type);
    }

    // ===========================
    // Participant
    // ===========================
    public RelationshipParticipant createParticipant(UUID entityId, Cardinality cardi, Participation parti) {
        EntityType entity = em.getEntity(entityId);
        RelationshipParticipant participant = new RelationshipParticipant(cardi, entity, parti);
        return participant;
    }

    // ===========================
    // export as DTO for transformer
    // ===========================
    public CommandDTO exportToDTO(UUID id){
        SchemaElement s = repo.getById(id);

    }
}
