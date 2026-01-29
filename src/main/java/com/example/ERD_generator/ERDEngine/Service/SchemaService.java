package com.example.ERD_generator.ERDEngine.Service;

import com.example.ERD_generator.ERDEngine.Domain.Attribute;
import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.Constraints.Constraint;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.common.ConstraintFactory;
import com.example.ERD_generator.ERDEngine.Manager.EntityManager;
import com.example.ERD_generator.ERDEngine.Manager.RelationshipManager;
import com.example.ERD_generator.ERDEngine.Repository.SchemaElementRepository;
import com.example.ERD_generator.common.type.AttributeType;
import com.example.ERD_generator.common.type.Cardinality;
import com.example.ERD_generator.common.type.ConstraintType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipParticipant;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.common.type.Participation;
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

        EntityType entity = em.getEntity(entityId);

//        entity.getAttributes().forEach(attr -> {
//            UUID attrId = attr.getId();
//            repo.delete(attrId);
//            repo.deleteAttributeCache(attrId);
//        });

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

    public UUID createAttribute(UUID parentId, String name, AttributeType type, List<Constraint> constraints){
        Attribute attr = new Attribute(name, type, constraints);
        SchemaElement parent = repo.getById(parentId);

        if (parent == null) throw new IllegalArgumentException("ParentEntry not found");

        if (parent instanceof EntityType){
            ((EntityType) parent).addAttribute(attr);
        }
        else {
            ((RelationshipType) parent).addAttribute(attr);
        }

        repo.save(attr);
        repo.saveAttributeCache(attr.getId(), parentId);
        return attr.getId();
    }

    public void deleteAttributeFromEntity(UUID entityId, UUID attrId) {

        EntityType entity = em.getEntity(entityId);

        if (entity == null) throw new IllegalArgumentException("Entity not found");

        entity.deleteAttribute(attrId);
        repo.delete(attrId);
        repo.deleteAttributeCache(attrId);
    }

    public void deleteAttribute(UUID attrId){
        UUID parentId = repo.getParentIdForAttribute(attrId);
        SchemaElement parent = repo.getById(parentId);

        if (parent == null) throw new IllegalArgumentException("ParentEntry not found");

        if (parent instanceof EntityType){
            Attribute attr = ((EntityType) parent).getAttribute(attrId);
            em.deleteAttribute(parentId, attr);
        }
        else {
            ((RelationshipType) parent).deleteAttribute(attrId);
        }

        repo.delete(attrId);
        repo.deleteAttributeCache(attrId);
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
    // getEntry
    // ===========================
    public SchemaElement getEntry(UUID id){
        return repo.getById(id);
    }
}
