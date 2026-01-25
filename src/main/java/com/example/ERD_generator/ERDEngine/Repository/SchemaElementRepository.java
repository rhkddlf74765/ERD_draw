package com.example.ERD_generator.ERDEngine.Repository;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Repository
public class SchemaElementRepository {

    private final Map<UUID, SchemaElement> elements = new ConcurrentHashMap<>();
    private final Map<UUID, UUID> attributeToEntityCache = new HashMap<>();

    public void save(SchemaElement element) {
        elements.put(element.getId(), element);
    }
    public void saveAttributeCache(UUID attrId, UUID entityId) {
        attributeToEntityCache.put(attrId, entityId);
    }
    public void deleteAttributeCache(UUID attrId){
        attributeToEntityCache.remove(attrId);
    }
    public UUID getParentIdForAttribute(UUID attrId){
        return attributeToEntityCache.get(attrId);
    }

    public void delete(UUID id) {
        elements.remove(id);
    }

    public SchemaElement getById(UUID id) {
        return elements.get(id);
    }

    // 웹 UI에 그리기 위해 모든 요소를 반환
    public List<SchemaElement> getAllElements() {
        return new ArrayList<>(elements.values());
    }

    // 특정 타입(예: Entity만) 추출하고 싶을 때
    public List<EntityType> getAllEntities() {
        return elements.values().stream()
                .filter(e -> e instanceof EntityType)
                .map(e -> (EntityType) e)
                .collect(Collectors.toList());
    }

}
