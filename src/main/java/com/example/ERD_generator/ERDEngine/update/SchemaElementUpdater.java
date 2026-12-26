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
     * 요청한 작업 공간에서 기존 element를 조회하고 visitor를 통해 타입별 update handler에 처리를 위임한다.
     * 줄 종류가 바뀌었으면 지우고 다시 만든다.
     *
     * @param command 수정 command
     * @return 수정 결과
     * @throws IllegalArgumentException 그 작업 공간에 고칠 요소가 없는 경우
     */
    public SchemaUpdateResult update(UpdateSchemaCommand command) {
        SchemaElement existing = schemaElementReader.getSchemaElement(
                command.targetElementId(),
                command.workspaceId()
        );

        if (!existing.getEntryType().equals(command.parsedDTO().getEntryType())) {
            Long ownerElementId = command instanceof UpdateSchemaCommand.UpdateAttributeCommand attributeCommand
                    ? attributeCommand.ownerElementId()
                    : null;
            return replaceExecutor.replace(existing, command.parsedDTO(), ownerElementId);
        }

        return existing.accept(visitorFactory.create(command));
    }
}
