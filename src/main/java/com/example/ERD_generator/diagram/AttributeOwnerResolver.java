package com.example.ERD_generator.diagram;

import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.ERDEngine.repository.AttributeRepository;
import com.example.ERD_generator.ERDEngine.repository.SchemaElementRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AttributeOwnerResolver {

    private final AttributeRepository attributeRepository;
    private final SchemaElementRepository schemaElementRepository;

    public Optional<String> resolveOwnerNodeId(Attribute attribute) {
        return attributeRepository.findRootOwnerId(attribute.getId())
                .flatMap(schemaElementRepository::findById)
                .map(this::toNodeId);
    }

    private String toNodeId(SchemaElement schemaElement) {
        return switch (schemaElement.getEntryType()) {
            case ENTITY -> "entity-" + schemaElement.getId();
            case RELATIONSHIP -> "relationship-" + schemaElement.getId();
            case ATTRIBUTE -> "attribute-" + schemaElement.getId();
            default -> throw new IllegalArgumentException("Unsupported schema element type");
        };
    }
}
