package com.example.ERD_generator.ERDEngine.update.visitor;

import com.example.ERD_generator.ERDEngine.command.UpdateSchemaCommand;
import com.example.ERD_generator.ERDEngine.update.handler.AttributeUpdateHandler;
import com.example.ERD_generator.ERDEngine.update.handler.EntityUpdateHandler;
import com.example.ERD_generator.ERDEngine.update.handler.RelationshipUpdateHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
/**
 * update command별 visitor 인스턴스를 생성한다.
 * command는 요청마다 달라지므로 visitor를 Spring singleton으로 두지 않고 factory에서 만든다.
 */
public class UpdateSchemaElementVisitorFactory {

    private final EntityUpdateHandler entityUpdateHandler;
    private final RelationshipUpdateHandler relationshipUpdateHandler;
    private final AttributeUpdateHandler attributeUpdateHandler;

    /**
     * 전달된 update command를 보관하는 visitor를 생성한다.
     */
    public UpdateSchemaElementVisitor create(UpdateSchemaCommand command) {
        return new UpdateSchemaElementVisitor(
                command,
                entityUpdateHandler,
                relationshipUpdateHandler,
                attributeUpdateHandler
        );
    }
}
