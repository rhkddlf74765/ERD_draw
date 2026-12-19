package com.example.ERD_generator.ERDEngine.create.handler;

import com.example.ERD_generator.ERDEngine.Domain.Constraints.Constraint;
import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.AttributeKind;
import com.example.ERD_generator.ERDEngine.Domain.attribute.CompositeAttribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.MultiAttribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.SingleAttribute;
import com.example.ERD_generator.ERDEngine.command.CreateSchemaCommand;
import com.example.ERD_generator.ERDEngine.reader.SchemaElementReader;
import com.example.ERD_generator.ERDEngine.repository.AttributeRepository;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedAttributeDTO;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.parsedConstraintDTO.ParsedConstraintDTO;
import com.example.ERD_generator.common.ConstraintFactory;
import com.example.ERD_generator.common.type.AttributeType;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
/**
 * Attribute 생성 책임을 담당하는 handler다.
 * Attribute는 반드시 소유 대상 element가 필요하므로 CreateAttributeCommand의 ownerElementId를 사용한다.
 */
public class AttributeCreateHandler implements SchemaElementCreateHandler<CreateSchemaCommand.CreateAttributeCommand> {

    private final AttributeRepository attributeRepository;
    private final SchemaElementReader schemaElementReader;

    @Override
    /**
     * Attribute DTO만 처리 대상으로 인정한다.
     */
    public boolean supports(CreateSchemaCommand command) {
        return command instanceof CreateSchemaCommand.CreateAttributeCommand;
    }

    @Override
    /**
     * ownerElementId로 같은 작업 공간의 소유 대상을 조회한 뒤 Attribute를 생성해 연결한다.
     *
     * @param command 속성 생성 command
     * @return 저장된 Attribute
     * @throws IllegalArgumentException ownerElementId가 없거나 그 작업 공간에 소유 대상이 없는 경우
     */
    public SchemaElement create(CreateSchemaCommand.CreateAttributeCommand command) {
        if (command.ownerElementId() == null) {
            throw new IllegalArgumentException("Attribute requires ownerElementId");
        }

        SchemaElement owner = schemaElementReader.getSchemaElement(command.ownerElementId(), command.workspaceId());

        return createAttribute(command.parsedDTO(), owner);
    }

    /**
     * AttributeKind와 composite child 여부에 따라 실제 Attribute 생성 방식을 결정한다.
     */
    private Attribute createAttribute(ParsedAttributeDTO dto, SchemaElement owner) {
        AttributeKind kind = dto.getAttributeKind();

        if (kind == AttributeKind.COMPOSITE) {
            Attribute newAttr = new CompositeAttribute(dto.getName(), owner.getWorkspaceId());
            injectAttributeToOwner(owner, newAttr);
            return attributeRepository.save(newAttr);
        }

        boolean needCompositeOwner = dto.getChildName() != null;
        String attrName = needCompositeOwner ? dto.getChildName() : dto.getName();

        List<Constraint> constraints = dto.getConstraints().stream()
                .map(this::createConstraint)
                .toList();

        Attribute newAttr = createNonCompositeAttribute(attrName, owner.getWorkspaceId(), dto.getAttributeType(), kind);
        injectConstraintsToAttribute(newAttr, constraints);

        if (needCompositeOwner) {
            Attribute compositeAttribute = schemaElementReader.getAttributeFromOwnerByName(dto.getName(), owner);

            if (compositeAttribute == null) {
                throw new IllegalArgumentException(
                        "Composite attribute must be declared first: " + dto.getName()
                );
            }

            if (!(compositeAttribute instanceof CompositeAttribute)) {
                throw new IllegalArgumentException(
                        "Attribute is not composite: " + dto.getName()
                );
            }

            compositeAttribute.addChild(newAttr);
            return attributeRepository.save(newAttr);
        }

        injectAttributeToOwner(owner, newAttr);
        return attributeRepository.save(newAttr);
    }

    /**
     * composite가 아닌 Attribute의 세부 타입을 생성한다.
     */
    private Attribute createNonCompositeAttribute(
            String attrName,
            Long workspaceId,
            AttributeType attributeType,
            AttributeKind kind
    ) {
        if (kind == AttributeKind.MULTIVALUED) {
            return new MultiAttribute(attrName, workspaceId, attributeType);
        }
        if (kind == AttributeKind.SINGLEVALUED) {
            return new SingleAttribute(attrName, workspaceId, attributeType);
        }
        throw new IllegalArgumentException("Unsupported attribute kind: " + kind);
    }

    /**
     * 생성된 Attribute를 EntityType 또는 RelationshipType에 연결한다.
     */
    private void injectAttributeToOwner(SchemaElement owner, Attribute attr) {
        attr.setWorkspaceId(owner.getWorkspaceId());

        if (owner instanceof EntityType entity) {
            entity.addAttribute(attr);
            return;
        }
        if (owner instanceof RelationshipType relationship) {
            relationship.addAttribute(attr);
            return;
        }
        throw new IllegalArgumentException("Attribute owner must be EntityType or RelationshipType");
    }

    /**
     * Single/Multi Attribute에 제약조건을 주입한다.
     */
    private void injectConstraintsToAttribute(Attribute attr, List<Constraint> constraints) {
        if (attr instanceof SingleAttribute singleAttribute) {
            singleAttribute.replaceConstraints(constraints);
            return;
        }
        if (attr instanceof MultiAttribute multiAttribute) {
            multiAttribute.replaceConstraints(constraints);
            return;
        }
        throw new IllegalArgumentException("Constraints cannot be injected into composite attribute");
    }

    /**
     * constraint DTO를 도메인 Constraint 객체로 변환한다.
     */
    private Constraint createConstraint(ParsedConstraintDTO dto) {
        return ConstraintFactory.createConstraint(dto.getType(), dto.getValues());
    }
}
