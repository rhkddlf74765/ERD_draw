package com.example.ERD_generator.ERDEngine.update;

import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.command.UpdateSchemaCommand;
import com.example.ERD_generator.ERDEngine.reader.SchemaElementReader;
import com.example.ERD_generator.ERDEngine.result.SchemaMutationResult.SchemaUpdateResult;
import com.example.ERD_generator.ERDEngine.update.support.SchemaElementReplaceExecutor;
import com.example.ERD_generator.ERDEngine.update.visitor.UpdateSchemaElementVisitorFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
/**
 * SchemaElement 수정 유스케이스를 조율한다.
 * 구체적인 수정 방식은 타입별 update handler가 결정한다.
 */
public class SchemaElementUpdater {

    private final SchemaElementReader schemaElementReader;
    private final UpdateSchemaElementVisitorFactory visitorFactory;
    private final SchemaElementReplaceExecutor replaceExecutor;

    /**
     * 기존 element를 조회하고 visitor를 통해 타입별 update handler에 처리를 위임한다.
     */
    public SchemaUpdateResult update(UpdateSchemaCommand command) {
        SchemaElement existing = schemaElementReader.getSchemaElement(command.targetElementId());

        if (!existing.getEntryType().equals(command.parsedDTO().getEntryType())) {
            Long ownerElementId = command instanceof UpdateSchemaCommand.UpdateAttributeCommand attributeCommand
                    ? attributeCommand.ownerElementId()
                    : null;
            return replaceExecutor.replace(existing, command.parsedDTO(), ownerElementId);
        }

        return existing.accept(visitorFactory.create(command));
    }
}
