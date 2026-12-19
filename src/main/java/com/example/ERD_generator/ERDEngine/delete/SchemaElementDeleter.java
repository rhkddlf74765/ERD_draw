package com.example.ERD_generator.ERDEngine.delete;

import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.ERDEngine.delete.handler.AttributeDeleteHandler;
import com.example.ERD_generator.ERDEngine.reader.SchemaElementReader;
import com.example.ERD_generator.ERDEngine.repository.SchemaElementRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
/**
 * SchemaElement 삭제 유스케이스를 조율한다.
 * cascade 대상 계산, visitor 실행, 삭제 결과 DTO 조립을 담당한다.
 */
public class SchemaElementDeleter {

    private final SchemaElementRepository repo;
    private final SchemaElementReader schemaElementReader;
    private final AttributeDeleteHandler attributeDeleteHandler;

    /**
     * 주어진 작업 공간에서 요소를 조회해 지운다. 속성은 소유 요소에서 먼저 떼어 낸다.
     *
     * @param elementId   지울 요소 id
     * @param workspaceId 요소가 속한 작업 공간 id
     * @throws IllegalArgumentException 그 작업 공간에 요소가 없는 경우
     */
    public void delete(Long elementId, Long workspaceId) {
        SchemaElement element = schemaElementReader.getSchemaElement(elementId, workspaceId);
        if (element instanceof Attribute attribute) {
            attributeDeleteHandler.delete(attribute);
            return;
        }

        repo.delete(element);
    }

    /**
     * 주어진 작업 공간에서 요소들을 목록 순서대로 지운다.
     *
     * @param elementIds  지울 요소 id. 연쇄 대상 계산 결과의 순서를 따른다
     * @param workspaceId 요소들이 속한 작업 공간 id
     * @throws IllegalArgumentException 그 작업 공간에 없는 요소가 있는 경우
     */
    public void deleteAllInOrder(List<Long> elementIds, Long workspaceId) {
        elementIds.forEach(elementId -> delete(elementId, workspaceId));
    }
}
