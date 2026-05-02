package com.example.ERD_generator.visualizer;

import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipParticipant;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.CompositeAttribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.MultiAttribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.SingleAttribute;
import com.example.ERD_generator.ERDEngine.repository.AttributeRepository;
import com.example.ERD_generator.ERDEngine.repository.SchemaElementRepository;
import com.example.ERD_generator.application.dto.requestDTO.classifier.DisplayMode;
import com.example.ERD_generator.diagram.DiagramData;
import com.example.ERD_generator.diagram.DiagramEdge;
import com.example.ERD_generator.diagram.DiagramNode;
import com.example.ERD_generator.diagram.DiagramShape;
import com.example.ERD_generator.diagram.DiagramNodeType;
import com.example.ERD_generator.diagram.ErdDiagram;
import com.example.ERD_generator.user.WorkSpace;
import com.example.ERD_generator.user.WorkSpaceRepository;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ErdDiagramService {

    private final SchemaElementRepository schemaElementRepository;
    private final AttributeRepository attributeRepository;
    private final WorkSpaceRepository workSpaceRepository;

    @Transactional
    public DiagramData buildAndStore(Long workspaceId, DisplayMode displayMode) {
        if (displayMode == DisplayMode.RELATIONAL_ONLY) {
            DiagramData empty = DiagramData.empty();
            store(workspaceId, empty);
            return empty;
        }

        List<SchemaElement> schemaElements = schemaElementRepository.findAllByWorkspaceId(workspaceId);

        List<DiagramNode> nodes = new ArrayList<>();
        List<DiagramEdge> edges = new ArrayList<>();
        int entityIndex = 0;
        int relationshipIndex = 0;
        int attributeIndex = 0;
        Map<Long, String> nodeIdsByElementId = new HashMap<>();

        for (SchemaElement schemaElement : schemaElements) {
            if (schemaElement instanceof EntityType entityType) {
                DiagramNode node = toEntityNode(entityType, entityIndex);
                nodes.add(node);
                nodeIdsByElementId.put(entityType.getId(), node.getId());
                entityIndex += 1;
                continue;
            }

            if (schemaElement instanceof RelationshipType relationshipType) {
                DiagramNode node = toRelationshipNode(relationshipType, relationshipIndex);
                nodes.add(node);
                nodeIdsByElementId.put(relationshipType.getId(), node.getId());
                relationshipIndex += 1;
                continue;
            }

            if (schemaElement instanceof Attribute attribute) {
                DiagramNode node = toAttributeNode(attribute, attributeIndex);
                nodes.add(node);
                nodeIdsByElementId.put(attribute.getId(), node.getId());
                attributeIndex += 1;
            }
        }

        for (SchemaElement schemaElement : schemaElements) {
            if (schemaElement instanceof RelationshipType relationshipType) {
                edges.addAll(toRelationshipEdges(relationshipType, nodeIdsByElementId));
                continue;
            }

            if (schemaElement instanceof Attribute attribute) {
                DiagramEdge edge = toAttributeEdge(attribute, nodeIdsByElementId);
                if (edge != null) {
                    edges.add(edge);
                }
            }
        }

        DiagramData diagramData = new DiagramData(nodes, edges);
        store(workspaceId, diagramData);
        return diagramData;
    }

    @Transactional(readOnly = true)
    public DiagramData readStoredDiagram(Long workspaceId, DisplayMode displayMode) {
        if (displayMode == DisplayMode.RELATIONAL_ONLY) {
            return DiagramData.empty();
        }

        WorkSpace workSpace = workSpaceRepository.findById(workspaceId)
                .orElseThrow(() -> new IllegalArgumentException("workspace not found"));
        workSpace.initializeDiagrams();
        DiagramData diagramData = workSpace.getErdDiagram().getDiagramData();
        return diagramData == null ? DiagramData.empty() : diagramData;
    }

    private DiagramNode toEntityNode(EntityType entity, int index) {
        List<String> attributes = entity.getAttributes().stream()
                .map(this::formatAttribute)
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
        DiagramNodeType nodeType = resolveAttributeNodeType(attribute);
        DiagramShape shape = DiagramShape.ELLIPSE;
        boolean underlineLabel = attribute instanceof MultiAttribute;
        boolean canHaveAttributeChildren = attribute instanceof CompositeAttribute;

        return new DiagramNode(
                "attribute-" + attribute.getId(),
                attribute.getName(),
                nodeType,
                shape,
                underlineLabel,
                canHaveAttributeChildren,
                70.0 + (index % 3) * 220.0,
                380.0 + (index / 3) * 140.0,
                200.0,
                90.0,
                List.of()
        );
    }

    private List<DiagramEdge> toRelationshipEdges(RelationshipType relationship, Map<Long, String> nodeIdsByElementId) {
        List<DiagramEdge> edges = new ArrayList<>();
        List<RelationshipParticipant> participants = relationship.getParticipants();

        if (participants == null || participants.size() < 2) {
            return edges;
        }

        String relationshipNodeId = nodeIdsByElementId.get(relationship.getId());
        if (relationshipNodeId == null) {
            return edges;
        }

        for (RelationshipParticipant target : participants) {
            String entityNodeId = nodeIdsByElementId.get(target.getEntity().getId());
            if (entityNodeId == null) {
                continue;
            }

            edges.add(new DiagramEdge(
                    relationshipNodeId,
                    entityNodeId,
                    target.getCardinality().name(),
                    target.getParticipation().name()
            ));
        }

        return edges;
    }

    private DiagramEdge toAttributeEdge(Attribute attribute, Map<Long, String> nodeIdsByElementId) {
        String attributeNodeId = nodeIdsByElementId.get(attribute.getId());
        if (attributeNodeId == null) {
            return null;
        }

        if (attribute.getParentAttribute() != null) {
            String parentAttributeNodeId = nodeIdsByElementId.get(attribute.getParentAttribute().getId());
            if (parentAttributeNodeId == null) {
                return null;
            }

            return new DiagramEdge(parentAttributeNodeId, attributeNodeId, "attribute", "ATTRIBUTE_CHILD");
        }

        Long ownerId = attributeRepository.findRootOwnerId(attribute.getId()).orElse(null);
        if (ownerId == null) {
            return null;
        }

        String ownerNodeId = nodeIdsByElementId.get(ownerId);
        if (ownerNodeId == null) {
            return null;
        }

        return new DiagramEdge(ownerNodeId, attributeNodeId, "attribute", "ATTRIBUTE_OWNER");
    }

    private String formatAttribute(Attribute attribute) {
        if (attribute == null) {
            return "";
        }

        return attribute.getName();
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

    private void store(Long workspaceId, DiagramData diagramData) {
        WorkSpace workSpace = workSpaceRepository.findById(workspaceId)
                .orElseThrow(() -> new IllegalArgumentException("workspace not found"));
        workSpace.initializeDiagrams();
        ErdDiagram erdDiagram = workSpace.getErdDiagram();
        erdDiagram.setDiagramData(diagramData);
    }
}
