package com.example.ERD_generator.diagram;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipParticipant;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElementVisitor;
import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.ERDEngine.service.AttributeService;
import com.example.ERD_generator.diagram.domain.DiagramEdge;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class ErdDiagramEdgeFactory {

    private final AttributeService attributeService;

    public List<DiagramEdge> create(SchemaElement element) {
        return element.accept(new EdgeVisitor(attributeService));
    }

    private record EdgeVisitor(
            AttributeService attributeService
    ) implements SchemaElementVisitor<List<DiagramEdge>> {

        @Override
        public List<DiagramEdge> visitEntity(EntityType entity) {
            return List.of();
        }

        @Override
        public List<DiagramEdge> visitRelationship(RelationshipType relationship) {
            if (!relationship.hasParticipants()) {
                return List.of();
            }

            List<DiagramEdge> edges = new ArrayList<>();
            String relationshipNodeId = "relationship-" + relationship.getId();

            for (RelationshipParticipant participant : relationship.getParticipants()) {
                if (participant.getEntity() == null) {
                    continue;
                }

                edges.add(new DiagramEdge(
                        relationshipNodeId,
                        "entity-" + participant.getEntity().getId(),
                        participant.getCardinality().name(),
                        participant.getParticipation().name()
                ));
            }

            return edges;
        }

        @Override
        public List<DiagramEdge> visitAttribute(Attribute attribute) {
            String attributeNodeId = "attribute-" + attribute.getId();

            if (attribute.getParentAttribute() != null) {
                return List.of(new DiagramEdge(
                        "attribute-" + attribute.getParentAttribute().getId(),
                        attributeNodeId,
                        null,
                        "ATTRIBUTE_CHILD"
                ));
            }

            SchemaElement parent = attributeService.getParent(attribute.getId());
            return List.of(new DiagramEdge(
                    toNodeId(parent),
                    attributeNodeId,
                    null,
                    "ATTRIBUTE_OWNER"
            ));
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
}
