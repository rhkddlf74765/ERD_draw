package com.example.ERD_generator.ERDEngine.delete;

import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.cascade.CascadeTargetResolver;
import com.example.ERD_generator.ERDEngine.command.DeleteSchemaCommand;
import com.example.ERD_generator.ERDEngine.delete.visitor.DeleteSchemaElementVisitor;
import com.example.ERD_generator.ERDEngine.reader.SchemaElementReader;
import com.example.ERD_generator.ERDEngine.result.SchemaDeleteResult;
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

    private final SchemaElementReader schemaElementReader;
    private final CascadeTargetResolver cascadeTargetResolver;
    private final DeleteSchemaElementVisitor deleteVisitor;

    /**
     * root element를 조회하고 타입별 삭제 visitor를 실행한다.
     */
    public SchemaDeleteResult delete(DeleteSchemaCommand command) {
        SchemaElement root = schemaElementReader.getSchemaElement(command.rootElementId());

        List<Long> deletedElementIds = cascadeTargetResolver.resolve(root.getId());
        root.accept(deleteVisitor);

        return new SchemaDeleteResult(root.getId(), deletedElementIds);
    }
}
