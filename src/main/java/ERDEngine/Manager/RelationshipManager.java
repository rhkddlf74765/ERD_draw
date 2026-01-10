package ERDEngine.Manager;

import ERDEngine.Domain.Relationship.RelationMappingType;
import ERDEngine.Domain.Relationship.RelationshipParticipant;
import ERDEngine.Domain.Relationship.RelationshipType;
import ERDEngine.Domain.SchemaElement;
import ERDEngine.Factory.SchemaElementFactory;

import java.util.*;

public class RelationshipManager {

    private final List<RelationshipType> relationships = new ArrayList<>();
    private final Map<String, List<RelationshipType>> entityRelationshipMap = new HashMap<>();
    private final Set<String> relationshipNames = new HashSet<>();

    public RelationshipType createRelationship(String name,
                                               List<RelationshipParticipant> dominators,
                                               RelationshipParticipant dominant) {

        if (isNameExists(name)) {
            throw new IllegalArgumentException("Relationship name already exists : "+name);
        }

        SchemaElement rel = SchemaElementFactory.createSchemaElement("RELAIONSHIP", name);
        RelationshipType relation = (RelationshipType) rel;

        // 1. 관계 객체에 데이터 주입 (타입 계산은 내부에서 1회만 발생)
        relation.setParticipants(dominators, dominant);

        relationships.add(relation);
        relationshipNames.add(name);

        // 2. 매니저의 인덱스 업데이트 (중복 순회 없이 처리)
        for (RelationshipParticipant p : dominators) {
            addToIndex(p.getEntity().getId(), relation);
        }
        if (dominant != null) {
            addToIndex(dominant.getEntity().getId(), relation);
        }

        return relation;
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

    public void updateRelationship(String relationId, String newName,List<RelationshipParticipant> newDominators,
                                   RelationshipParticipant newDominant){

        RelationshipType rel = getRelationshipById(relationId);

        if (!rel.getName().equals(newName)){
            if (isNameExists(newName)) {
                throw new IllegalArgumentException("Relationship name already exists : "+newName);
            }
            relationshipNames.remove(rel.getName());
            rel.setName(newName);
            relationshipNames.add(newName);
        }

        Set<String> oldIds = rel.getAllParticipantsId();
        Set<String> newIds = new HashSet<>();
        newDominators.forEach(d -> newIds.add(d.getEntity().getId()));
        if (newDominant != null) newIds.add(newDominant.getEntity().getId());

        Set<String> removedIds = new HashSet<>(oldIds);
        removedIds.removeAll(newIds);
        removedIds.forEach(id -> removeFromIndex(id, rel));

        Set<String> addedIds = new HashSet<>(newIds);
        addedIds.removeAll(oldIds);
        addedIds.forEach(id -> addToIndex(id, rel));

        rel.setParticipants(newDominators, newDominant);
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

            if (type != RelationMappingType.N_ARY){
                // 이름 셋에서 제거
                relationshipNames.remove(rel.getName());
                // 전체 리스트에서 제거
                relationships.remove(rel);
            }
        }
    }

    private boolean isNameExists(String name){
        return relationshipNames.contains(name);
    }
}
