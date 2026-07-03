package com.example.ERD_generator.diagram;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElementVisitor;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import org.springframework.stereotype.Component;

@Component
public class ErdDiagramLayout {

    public DiagramPosition positionOf(SchemaElement element, int order) {
        return element.accept(new PositionVisitor(order));
    }

    private record PositionVisitor(int order) implements SchemaElementVisitor<DiagramPosition> {

        @Override
        public DiagramPosition visitEntity(EntityType entity) {
            return new DiagramPosition(
                    40.0 + (order % 2) * 300.0,
                    40.0 + (order / 2) * 220.0,
                    240.0,
                    null
            );
        }

        @Override
        public DiagramPosition visitRelationship(RelationshipType relationship) {
            return new DiagramPosition(
                    180.0 + (order % 2) * 300.0,
                    140.0 + (order / 2) * 220.0,
                    180.0,
                    120.0
            );
        }

        @Override
        public DiagramPosition visitAttribute(Attribute attribute) {
            return new DiagramPosition(
                    70.0 + (order % 3) * 220.0,
                    380.0 + (order / 3) * 140.0,
                    200.0,
                    90.0
            );
        }
    }
}
