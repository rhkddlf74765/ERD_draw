package com.example.ERD_generator.ERDEngine.cascade;

import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.cascade.visitor.CascadeCollectVisitor;
import com.example.ERD_generator.ERDEngine.reader.SchemaElementReader;
import com.example.ERD_generator.ERDEngine.repository.RelationshipRepository;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
/**
 * 특정 SchemaElement 삭제 시 함께 제거되어야 하는 element ID 목록을 계산한다.
 */
public class CascadeTargetResolver {

    private final SchemaElementReader schemaElementReader;
    private final RelationshipRepository relationshipRepository;

    /**
     * rootElementId를 시작점으로 cascade 삭제 대상 ID를 정렬된 목록으로 반환한다.
     */
    public List<Long> resolve(Long rootElementId) {
        SchemaElement root = schemaElementReader.getSchemaElement(rootElementId);

        Set<Long> result = new HashSet<>();
        collect(root, result);

        return result.stream()
                .sorted()
                .toList();
    }

    /**
     * 이미 방문한 element를 제외하면서 visitor 기반으로 하위 삭제 대상을 재귀 탐색한다.
     */
    private void collect(SchemaElement element, Set<Long> result) {
        if (element == null || element.getId() == null || !result.add(element.getId())) {
            return;
        }

        element.accept(new CascadeCollectVisitor(
                relationshipRepository,
                result,
                this::collect
        ));
    }
}
