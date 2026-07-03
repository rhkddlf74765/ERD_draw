package com.example.ERD_generator.diagram;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElementVisitor;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.CompositeAttribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.MultiAttribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.SingleAttribute;
import com.example.ERD_generator.diagram.domain.DiagramNode;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ErdDiagramNodeFactory {

    public DiagramNode create(SchemaElement element, DiagramPosition position) {
        return element.accept(new NodeVisitor(position));
    }

    private record NodeVisitor(DiagramPosition position) implements SchemaElementVisitor<DiagramNode> {

        @Override
        public DiagramNode visitEntity(EntityType entity) {
            return new DiagramNode(
                    "entity-" + entity.getId(),
                    entity.getName(),
                    DiagramNodeType.ENTITY,
                    DiagramShape.ROUNDED_RECTANGLE,
                    false,
                    false,
                    position.x(),
                    position.y(),
                    position.w(),
                    position.h(),
                    List.of()
            );
        }

        @Override
        public DiagramNode visitRelationship(RelationshipType relationship) {
            return new DiagramNode(
                    "relationship-" + relationship.getId(),
                    relationship.getName(),
                    DiagramNodeType.RELATIONSHIP,
                    DiagramShape.DIAMOND,
                    false,
                    false,
                    position.x(),
                    position.y(),
                    position.w(),
                    position.h(),
                    List.of()
            );
        }

        @Override
        public DiagramNode visitAttribute(Attribute attribute) {
            return new DiagramNode(
                    "attribute-" + attribute.getId(),
                    attribute.getName(),
                    resolveAttributeNodeType(attribute),
                    DiagramShape.ELLIPSE,
                    attribute instanceof MultiAttribute,
                    attribute instanceof CompositeAttribute,
                    position.x(),
                    position.y(),
                    position.w(),
                    position.h(),
                    List.of()
            );
        }

        private DiagramNodeType resolveAttributeNodeType(Attribute attribute) {
            if (attribute instanceof CompositeAttribute) {
                return DiagramNodeType.COMPOSITE_ATTRIBUTE;
            }
            if (attribute instanceof MultiAttribute) {
                return DiagramNodeType.MULTIVALUED_ATTRIBUTE;
            }
            if (attribute instanceof SingleAttribute) {
                return DiagramNodeType.SINGLE_ATTRIBUTE;
            }
            return DiagramNodeType.SINGLE_ATTRIBUTE;
        }
    }
}
