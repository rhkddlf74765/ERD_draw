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
     * root element를 조회하고 타입별 삭제 visitor를 실행한다.
     */
    public void delete(Long elementId) {
        SchemaElement element = schemaElementReader.getSchemaElement(elementId);
        if (element instanceof Attribute attribute) {
            attributeDeleteHandler.delete(attribute);
            return;
        }

        repo.delete(element);
    }

    public void deleteAllInOrder(List<Long> elementIds) {
        elementIds.forEach(this::delete);
    }
}
