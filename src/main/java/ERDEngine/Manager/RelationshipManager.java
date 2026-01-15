package ERDEngine.Manager;

import ERDEngine.Domain.Relationship.RelationMappingType;
import ERDEngine.Domain.Relationship.RelationshipParticipant;
import ERDEngine.Domain.Relationship.RelationshipType;

import java.util.*;

public class RelationshipManager {

    private final List<RelationshipType> relationships = new ArrayList<>();
    //   <EntityId, RelationshipType>
    private final Map<String, List<RelationshipType>> entityRelationshipMap = new HashMap<>();
    private final Set<String> relationshipNames = new HashSet<>();

    public String addRelationship(RelationshipType relation) {

        if (isNameDuplicated(relation.getName())) {
            throw new IllegalArgumentException("Relationship name already exists : "+relation.getName());
        }

        // 1. 관계 객체에 데이터 주입 (타입 계산은 내부에서 1회만 발생)
        List<RelationshipParticipant> dominators = relation.getDominators();
        RelationshipParticipant dominant = relation.getDominant();

        relation.setParticipants(dominators, dominant);

        relationships.add(relation);
        relationshipNames.add(relation.getName());

        // 2. 매니저의 인덱스 업데이트 (중복 순회 없이 처리)
        Set<String> pId = relation.getAllParticipantsId();
        for (String id : pId){
            addToIndex(id, relation);
        }

        return relation.getId();
    }

    public void deleteRelationship(String id){
        RelationshipType rel = getRelationshipById(id);

        relationships.remove(rel);
        relationshipNames.remove(rel.getName());

        // delete all mapping with the relationship
        Set<String> participants = rel.getAllParticipantsId();
        for(String pId : participants){
            removeFromIndex(pId, rel);
        }
    }

    private void addToIndex(String entityId, RelationshipType relation) {
        entityRelationshipMap.computeIfAbsent(entityId, k -> new ArrayList<>()).add(relation);
    }

    private void removeFromIndex(String entityId, RelationshipType relation) {
        List<RelationshipType> rels = entityRelationshipMap.get(entityId);
        if (rels != null) {
            rels.remove(relation);
            if (rels.isEmpty()) entityRelationshipMap.remove(entityId);
        }
    }

    public RelationshipType getRelationshipById(String relationId) {
        return relationships.stream()
                .filter(r -> r.getId().equals(relationId))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("No Relationship with id : "+relationId));
    }

    public List<RelationshipType> getRelationshipsByEntity(String entityId){
        return entityRelationshipMap.getOrDefault(entityId, Collections.emptyList());
    }

    public void cleanupRelationshipsForEntity(String entityId){
        List<RelationshipType> targets = new ArrayList<>(getRelationshipsByEntity(entityId));

        for (RelationshipType rel : targets) {
            RelationMappingType type = rel.getMappingType();
            // 모든 관련 엔티티의 인덱스에서 이 관계 제거
            rel.getAllParticipantsId().forEach(id -> removeFromIndex(id, rel));
            // 이름 셋에서 제거
            relationshipNames.remove(rel.getName());
            // 전체 리스트에서 제거
            relationships.remove(rel);
        }
    }

    private boolean isNameDuplicated(String name) {
        return relationshipNames.contains(name);
    }
}
