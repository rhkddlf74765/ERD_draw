package ERDEngine.Repository;

import ERDEngine.Domain.EntityType;
import ERDEngine.Domain.SchemaElement;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Repository
public class SchemaElementRepository {

    private final Map<String, SchemaElement> elements = new ConcurrentHashMap<>();

    public void save(SchemaElement element) {
        elements.put(element.getId(), element);
    }

    public void delete(String id) {
        elements.remove(id);
    }

    public SchemaElement findById(String id) {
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
