package service;

import domain.Schema.Domain.*;
import domain.Schema.Domain.Constraints.Constraint;
import domain.Schema.Domain.Constraints.ConstraintType;
import domain.Schema.Domain.Relationship.Cardinality;
import domain.Schema.Domain.Relationship.Participation;
import domain.Schema.Domain.Relationship.RelationshipParticipant;
import domain.Schema.Domain.Relationship.RelationshipType;
import domain.Schema.Factory.SchemaElementFactory;
import domain.Schema.Repository.SchemaElementRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
public class SchemaService {

    private final SchemaElementRepository repo;

    public SchemaService(SchemaElementRepository repo) {
        this.repo = repo;
    }

    public EntityType createEntity(String name) {
        if (repo.getEntityByName(name) != null) {
            throw new IllegalArgumentException("Entity already exists: " + name);
        }

        SchemaElement element = SchemaElementFactory.createSchemaElement("ENTITY",name);
        EntityType entity = (EntityType) element;
        repo.addEntity(entity);

        return entity;
    }

    public void deleteEntity(String entityId) {
        EntityType entity = repo.getEntityById(entityId);
        if (entity == null) {
            throw new IllegalArgumentException("Entity not found: " + entityId);
        }

        // 엔티티를 참조 중인 관계가 있는지 검사
        Set<RelationshipType> rels = repo.getRelationshipsForEntity(entityId);
        if (!rels.isEmpty()) {
            throw new IllegalStateException("Cannot delete entity. It is used in relationships.");
        }

        repo.removeEntity(entityId);
    }

    public EntityType getEntity(String id) {
        return repo.getEntityById(id);
    }

    // ===========================
    // RELATIONSHIP MANAGEMENT
    // ===========================

    public RelationshipType createRelationship(String name) {
        if (repo.getRelationshipByName(name) != null) {
            throw new IllegalArgumentException("Relationship already exists: " + name);
        }
        SchemaElement element = SchemaElementFactory.createSchemaElement("RELATIONSHIP",name);
        RelationshipType rel = (RelationshipType) element;
        repo.addRelationship(rel);
        return rel;
    }

    public RelationshipParticipant createRelationshipParticipant(String entityId, Cardinality cardi, Participation parti) {
        EntityType entity = repo.getEntityById(entityId);
        if (entity == null) {
            throw new IllegalArgumentException("Entity not found: " + entityId);
        }
        RelationshipParticipant relPart = new RelationshipParticipant(cardi, entity, parti);
        return relPart;
    }

    public void insertParticipant(String relId, RelationshipParticipant participant) {
        RelationshipType rel = repo.getRelationshipById(relId);
        if (rel == null) {
            throw new IllegalArgumentException("Relationship not found: " + relId);
        }

        EntityType entity = participant.getEntity();
        entity.addRelationship(rel);
        rel.addParticipant(participant);
    }

    public void deleteParticipant(String relId, RelationshipParticipant participant) {
        RelationshipType rel = repo.getRelationshipById(relId);
        if (rel == null) {
            throw new IllegalArgumentException("Relationship not found: " + relId);
        }
        EntityType entity = participant.getEntity();
        entity.deleteRelationship(rel);
        rel.deleteParticipant(participant);
    }

    public void deleteRelationship(String relationshipId) {
        RelationshipType rel = repo.getRelationshipById(relationshipId);
        if (rel == null) {
            throw new IllegalArgumentException("Relationship not found: " + relationshipId);
        }

        // delete connected relation info in entity
        Set<RelationshipParticipant> participants = rel.getParticipants();
        if (!participants.isEmpty()) {
            for (RelationshipParticipant participant : participants) {
                EntityType entity = participant.getEntity();
                entity.deleteRelationship(rel);
            }
        }

        // delete the relationship in repo
        repo.removeRelationship(relationshipId);
    }

    public RelationshipType getRelationship(String id) {
        return repo.getRelationshipById(id);
    }

    // ===========================
    // ATTRIBUTE MANAGEMENT
    // ===========================

    public void addAttributeToEntity(String entityId, Attribute attr) {

        EntityType entity = repo.getEntityById(entityId);
        if (entity == null) {
            throw new IllegalArgumentException("Entity not found: " + entityId);
        }

        entity.addAttribute(attr);
    }

    public void deleteAttributeFromEntity(String entityId, String attrName) {

        EntityType entity = repo.getEntityById(entityId);
        if (entity == null) {
            throw new IllegalArgumentException("Entity not found: " + entityId);
        }

        entity.deleteAttribute(attrName);
    }


    // ===========================
    // CONSTRAINT MANAGEMENT
    // ===========================

    public Constraint createReferConstraint(String entityId, String attrName, String referedEntityId, String referedAttributeId) {
        EntityType entity = repo.getEntityById(entityId);
        if (entity == null) {
            throw new IllegalArgumentException("Entity not found: " + entityId);
        }
        Attribute attr = entity.getAttribute(attrName);
        if (attr == null) {
            throw new IllegalArgumentException("Attribute not found: " + attrName);
        }

        EntityType referedEntity = repo.getEntityById(referedEntityId);
        if (referedEntity == null) {
            throw new IllegalArgumentException("Refered entity not found: " + referedEntityId);
        }
        Attribute referedAttribute = referedEntity.getAttribute(referedAttributeId);
        if (referedAttribute == null) {
            throw new IllegalArgumentException("Refered attribute not found: " + referedAttributeId);
        }

        Constraint con = new Constraint(ConstraintType.FOREIGN_KEY, referedEntityId, referedAttributeId);
        attr.addConstraint(con);
        return con;
    }

    public void addConstraint(String entityId, String attrName, Constraint constraint) {

        EntityType entity = repo.getEntityById(entityId);
        if (entity == null) {
            throw new IllegalArgumentException("Entity not found: " + entityId);
        }

        Attribute attr = entity.getAttribute(attrName);
        if (attr == null) {
            throw new IllegalArgumentException("Attribute not found: " + attrName);
        }

        attr.addConstraint(constraint);
    }

    public void removeConstraint(String entityId, String attrName, Constraint constraint) {

        EntityType entity = repo.getEntityById(entityId);
        if (entity == null) throw new IllegalArgumentException("Entity not found");

        Attribute attr = entity.getAttribute(attrName);
        if (attr == null) throw new IllegalArgumentException("Attribute not found");

        attr.deleteConstraint(constraint);
    }


    // for test using MERMAID.js
    public String exportToMermaid() {
        StringBuilder sb = new StringBuilder();
        sb.append("erDiagram\n");

        // 1. 엔티티와 속성 출력 (ID 대신 Name 사용)
        for (EntityType entity : repo.getAllEntities()) {
            // 엔티티 이름에 공백이 있을 수 있으므로 공백을 제거하거나 언더바(_)로 치환
            String entityName = entity.getName().replaceAll("\\s+", "_");
            sb.append("    ").append(entityName).append(" {\n");

            for (Attribute attr : entity.getAttributes()) {
                sb.append("        ").append(attr.getType()).append(" ").append(attr.getName());
                if (attr.hasConstraint(ConstraintType.PRIMARY_KEY)) {
                    sb.append(" PK"); // PK 표시 추가
                }
                sb.append("\n");
            }
            sb.append("    }\n");
        }

        // 2. 관계 출력 (참여 엔티티의 Name 사용)
        for (RelationshipType rel : repo.getAllRelationships()) {
            List<RelationshipParticipant> parts = new ArrayList<>(rel.getParticipants());
            if (parts.size() >= 2) {
                String e1 = parts.get(0).getEntity().getName().replaceAll("\\s+", "_");
                String e2 = parts.get(1).getEntity().getName().replaceAll("\\s+", "_");

                // 라벨(관계명)은 따옴표로 감싸서 공백이나 특수문자 허용
                sb.append("    ").append(e1).append(" ||--o{ ").append(e2)
                        .append(" : \"").append(rel.getName()).append("\"\n");
            }
        }
        return sb.toString();
    }

}
