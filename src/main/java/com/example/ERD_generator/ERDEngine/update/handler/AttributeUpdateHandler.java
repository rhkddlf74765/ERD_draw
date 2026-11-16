package com.example.ERD_generator.ERDEngine.update.handler;

import com.example.ERD_generator.ERDEngine.Domain.Constraints.Constraint;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.result.SchemaMutationResult.SchemaUpdateResult;
import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.MultiAttribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.SingleAttribute;
import com.example.ERD_generator.ERDEngine.command.UpdateSchemaCommand;
import com.example.ERD_generator.application.converter.SchemaElementConverter;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedAttributeDTO;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.parsedConstraintDTO.ParsedConstraintDTO;
import com.example.ERD_generator.application.schema.source.SchemaElementSource;
import com.example.ERD_generator.common.ConstraintFactory;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
/**
 * Attribute 수정 정책을 담당하는 handler다.
 */
public class AttributeUpdateHandler implements SchemaElementUpdateHandler<Attribute> {

    private final SchemaElementConverter<SchemaElement, SchemaElementSource> sourceMapper;

    @Override
    /**
     * Attribute 수정 방식을 결정하고 수행한다.
     * 현재 정책은 replace이며, 이후 kind/owner/constraint 변경 여부에 따라 분기할 수 있다.
     */
    public SchemaUpdateResult update(Attribute existing, UpdateSchemaCommand command) {
        if (!(command instanceof UpdateSchemaCommand.UpdateAttributeCommand attributeCommand)) {
            throw new IllegalArgumentException("Type mismatch");
        }

        updateAttribute(existing, attributeCommand.parsedDTO());

        return new SchemaUpdateResult(
                false,
                List.of(),
                existing.getId(),
                sourceMapper.convert(existing)
        );
    }

    /**
     * Attribute의 공통 필드와 세부 타입별 수정 가능한 필드를 갱신한다.
     */
    private void updateAttribute(Attribute existing, ParsedAttributeDTO dto) {
        if (existing.getKind() != dto.getAttributeKind()) {
            throw new IllegalArgumentException("Attribute kind mismatch");
        }

        existing.setName(resolveAttributeName(dto));

        if (existing instanceof SingleAttribute singleAttribute) {
            singleAttribute.setDataType(dto.getAttributeType());
            singleAttribute.replaceConstraints(createConstraints(dto));
            return;
        }

        if (existing instanceof MultiAttribute multiAttribute) {
            multiAttribute.setDataType(dto.getAttributeType());
            multiAttribute.replaceConstraints(createConstraints(dto));
        }
    }

    /**
     * composite child 문법을 고려해 실제 Attribute 이름을 결정한다.
     */
    private String resolveAttributeName(ParsedAttributeDTO dto) {
        if (dto.getChildName() != null) {
            return dto.getChildName();
        }
        return dto.getName();
    }

    /**
     * constraint DTO 목록을 도메인 Constraint 목록으로 변환한다.
     */
    private List<Constraint> createConstraints(ParsedAttributeDTO dto) {
        return dto.getConstraints().stream()
                .map(this::createConstraint)
                .toList();
    }

    /**
     * constraint DTO를 도메인 Constraint 객체로 변환한다.
     */
    private Constraint createConstraint(ParsedConstraintDTO dto) {
        return ConstraintFactory.createConstraint(dto.getType(), dto.getValues());
    }
}
