package com.example.ERD_generator.diagram;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipParticipant;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.CompositeAttribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.MultiAttribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.SingleAttribute;
import com.example.ERD_generator.ERDEngine.repository.AttributeRepository;
import com.example.ERD_generator.ERDEngine.repository.EntityTypeRepository;
import com.example.ERD_generator.ERDEngine.repository.RelationshipRepository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.example.ERD_generator.diagram.domain.DiagramData;
import com.example.ERD_generator.diagram.domain.DiagramEdge;
import com.example.ERD_generator.diagram.domain.DiagramNode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ErdDiagramBuilder {

    private final EntityTypeRepository entityTypeRepository;
    private final RelationshipRepository relationshipRepository;
    private final AttributeRepository attributeRepository;

    public DiagramData build(Long workspaceId) {
        List<EntityType> entityTypes = entityTypeRepository.findAllByWorkspaceId(workspaceId).stream()
                .sorted(Comparator.comparingLong(EntityType::getId))
                .toList();
        List<RelationshipType> relationshipTypes = relationshipRepository.findAllByWorkspaceId(workspaceId).stream()
                .sorted(Comparator.comparingLong(RelationshipType::getId))
                .toList();

        List<DiagramNode> nodes = new ArrayList<>();
        List<DiagramEdge> edges = new ArrayList<>();
        Map<Long, String> nodeIdsByElementId = new HashMap<>();
        int[] attributeIndex = {0};

        for (int entityIndex = 0; entityIndex < entityTypes.size(); entityIndex++) {
            EntityType entityType = entityTypes.get(entityIndex);
            DiagramNode entityNode = toEntityNode(entityType, entityIndex);
            nodes.add(entityNode);
            nodeIdsByElementId.put(entityType.getId(), entityNode.getId());
            appendAttributeSubtree(entityType.getAttributes(), entityNode.getId(), nodes, edges, nodeIdsByElementId, attributeIndex);
        }

        for (int relationshipIndex = 0; relationshipIndex < relationshipTypes.size(); relationshipIndex++) {
            RelationshipType relationshipType = relationshipTypes.get(relationshipIndex);
            DiagramNode relationshipNode = toRelationshipNode(relationshipType, relationshipIndex);
            nodes.add(relationshipNode);
            nodeIdsByElementId.put(relationshipType.getId(), relationshipNode.getId());
            appendAttributeSubtree(relationshipType.getAttributes(), relationshipNode.getId(), nodes, edges, nodeIdsByElementId, attributeIndex);
            edges.addAll(createRelationshipEdges(relationshipType, nodeIdsByElementId));
        }

        return new DiagramData(nodes, edges);
    }

    public DiagramNode createNode(SchemaElement schemaElement, int index) {
        if (schemaElement instanceof EntityType entityType) {
            return toEntityNode(entityType, index);
        }
        if (schemaElement instanceof RelationshipType relationshipType) {
            return toRelationshipNode(relationshipType, index);
        }
        if (schemaElement instanceof Attribute attribute) {
            return toAttributeNode(attribute, index);
        }
        throw new IllegalArgumentException("Unsupported schema element type: " + schemaElement.getClass().getName());
    }

    public void appendAttributeSubtree(
            List<Attribute> attributes,
            String ownerNodeId,
            List<DiagramNode> nodes,
            List<DiagramEdge> edges,
            Map<Long, String> nodeIdsByElementId,
            int[] attributeIndex
    ) {
        if (attributes == null || attributes.isEmpty()) {
            return;
        }

        for (Attribute attribute : attributes) {
            addAttributeNodeRecursive(attribute, ownerNodeId, null, nodes, edges, nodeIdsByElementId, attributeIndex);
        }
    }

    public List<DiagramEdge> createRelationshipEdges(RelationshipType relationship, Map<Long, String> nodeIdsByElementId) {
        List<DiagramEdge> edges = new ArrayList<>();
        List<RelationshipParticipant> participants = relationship.getParticipants();
        if (participants == null || participants.size() < 2) {
            return edges;
        }

        String relationshipNodeId = nodeIdsByElementId.get(relationship.getId());
        if (relationshipNodeId == null) {
            return edges;
        }

        for (RelationshipParticipant participant : participants) {
            String entityNodeId = nodeIdsByElementId.get(participant.getEntity().getId());
            if (entityNodeId == null) {
                continue;
            }

            edges.add(new DiagramEdge(
                    relationshipNodeId,
                    entityNodeId,
                    participant.getCardinality().name(),
                    participant.getParticipation().name()
            ));
        }
        return edges;
    }

    public DiagramEdge createAttributeEdge(Attribute attribute, Map<Long, String> nodeIdsByElementId) {
        String attributeNodeId = nodeIdsByElementId.get(attribute.getId());
        if (attributeNodeId == null) {
            return null;
        }

        if (attribute.getParentAttribute() != null) {
            String parentAttributeNodeId = nodeIdsByElementId.get(attribute.getParentAttribute().getId());
            return parentAttributeNodeId == null ? null : new DiagramEdge(parentAttributeNodeId, attributeNodeId, null, "ATTRIBUTE_CHILD");
        }

        Long ownerId = attributeRepository.findRootOwnerId(attribute.getId()).orElse(null);
        if (ownerId == null) {
            return null;
        }

        String ownerNodeId = nodeIdsByElementId.get(ownerId);
        return ownerNodeId == null ? null : new DiagramEdge(ownerNodeId, attributeNodeId, null, "ATTRIBUTE_OWNER");
    }

    private void addAttributeNodeRecursive(
            Attribute attribute,
            String ownerNodeId,
            String parentAttributeNodeId,
            List<DiagramNode> nodes,
            List<DiagramEdge> edges,
            Map<Long, String> nodeIdsByElementId,
            int[] attributeIndex
    ) {
        DiagramNode attributeNode = toAttributeNode(attribute, attributeIndex[0]++);
        nodes.add(attributeNode);
        nodeIdsByElementId.put(attribute.getId(), attributeNode.getId());

        if (parentAttributeNodeId != null) {
            edges.add(new DiagramEdge(parentAttributeNodeId, attributeNode.getId(), null, "ATTRIBUTE_CHILD"));
        } else {
            edges.add(new DiagramEdge(ownerNodeId, attributeNode.getId(), null, "ATTRIBUTE_OWNER"));
        }

        if (attribute instanceof CompositeAttribute compositeAttribute) {
            for (Attribute child : compositeAttribute.getChildAttributes()) {
                addAttributeNodeRecursive(child, ownerNodeId, attributeNode.getId(), nodes, edges, nodeIdsByElementId, attributeIndex);
            }
        }
    }

    private DiagramNode toEntityNode(EntityType entity, int index) {
        List<String> attributes = entity.getAttributes().stream()
                .map(Attribute::getName)
                .toList();
        return new DiagramNode(
                "entity-" + entity.getId(),
                entity.getName(),
                DiagramNodeType.ENTITY,
                DiagramShape.ROUNDED_RECTANGLE,
                false,
                false,
                40.0 + (index % 2) * 300.0,
                40.0 + (index / 2) * 220.0,
                240.0,
                null,
                attributes
        );
    }

    private DiagramNode toRelationshipNode(RelationshipType relationship, int index) {
        return new DiagramNode(
                "relationship-" + relationship.getId(),
                relationship.getName(),
                DiagramNodeType.RELATIONSHIP,
                DiagramShape.DIAMOND,
                false,
                false,
                180.0 + (index % 2) * 300.0,
                140.0 + (index / 2) * 220.0,
                180.0,
                120.0,
                List.of()
        );
    }

    private DiagramNode toAttributeNode(Attribute attribute, int index) {
        return new DiagramNode(
                "attribute-" + attribute.getId(),
                attribute.getName(),
                resolveAttributeNodeType(attribute),
                DiagramShape.ELLIPSE,
                attribute instanceof MultiAttribute,
                attribute instanceof CompositeAttribute,
                70.0 + (index % 3) * 220.0,
                380.0 + (index / 3) * 140.0,
                200.0,
                90.0,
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
