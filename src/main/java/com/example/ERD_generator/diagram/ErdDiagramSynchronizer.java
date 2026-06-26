package com.example.ERD_generator.diagram;

import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.ERDEngine.repository.SchemaElementRepository;
import com.example.ERD_generator.diagram.domain.DiagramData;
import com.example.ERD_generator.diagram.domain.DiagramEdge;
import com.example.ERD_generator.diagram.domain.DiagramNode;
import com.example.ERD_generator.diagram.domain.ErdDiagram;
import com.example.ERD_generator.diagram.repository.ErdDiagramRepository;
import com.example.ERD_generator.user.workSpace.WorkSpaceRepository;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class ErdDiagramSynchronizer {

    private final WorkSpaceRepository workSpaceRepository;
    private final ErdDiagramRepository erdDiagramRepository;
    private final SchemaElementRepository schemaElementRepository;
    private final ErdDiagramBuilder erdDiagramBuilder;

    @Transactional
    public DiagramMutationResult applyMutation(
            Long workspaceId,
            Collection<Long> requestedUpsertElementIds,
            Collection<Long> removedElementIds
    ) {
        ErdDiagram erdDiagram = loadErdDiagram(workspaceId);

        List<String> removedNodeIds = removeNodes(erdDiagram, removedElementIds);

        DiagramData patch = upsertElements(workspaceId, erdDiagram, requestedUpsertElementIds);
        return new DiagramMutationResult(patch, removedNodeIds);
    }

    private ErdDiagram loadErdDiagram(Long workspaceId) {
        if (!workSpaceRepository.existsById(workspaceId)) {
            throw new IllegalArgumentException("workspace not found");
        }
        return erdDiagramRepository.findByWorkspaceId(workspaceId)
                .orElseGet(() -> erdDiagramRepository.save(ErdDiagram.create(workspaceId)));
    }

    private List<String> removeNodes(ErdDiagram erdDiagram, Collection<Long> removedElementIds) {
        if (removedElementIds == null || removedElementIds.isEmpty()) {
            return List.of();
        }

        Set<Long> targets = removedElementIds.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));

        List<String> removedNodeIds = erdDiagram.getDiagramData().getNodes().stream()
                .map(DiagramNode::getId)
                .filter(Objects::nonNull)
                .filter(nodeId -> {
                    Long elementId = extractElementId(nodeId);
                    return elementId != null && targets.contains(elementId);
                })
                .toList();

        removedNodeIds.forEach(erdDiagram::deleteNode);
        return removedNodeIds;
    }

    private DiagramData upsertElements(Long workspaceId, ErdDiagram erdDiagram, Collection<Long> requestedUpsertElementIds) {
        Set<Long> upsertElementIds = expandUpsertElementIds(workspaceId, requestedUpsertElementIds);
        if (upsertElementIds.isEmpty()) {
            return DiagramData.empty();
        }

        List<SchemaElement> elements = schemaElementRepository.findAllByWorkspaceIdAndIdIn(workspaceId, upsertElementIds).stream()
                .sorted(Comparator.comparingLong(SchemaElement::getId))
                .toList();

        Map<Long, String> nodeIdsByElementId = erdDiagram.getDiagramData().getNodes().stream()
                .filter(node -> node.getId() != null)
                .filter(node -> extractElementId(node.getId()) != null)
                .collect(Collectors.toMap(
                        node -> Objects.requireNonNull(extractElementId(node.getId())),
                        DiagramNode::getId,
                        (left, right) -> left
                ));

        List<DiagramNode> patchNodes = new ArrayList<>();
        List<DiagramEdge> patchEdges = new ArrayList<>();

        for (SchemaElement element : elements) {
            DiagramNode node = erdDiagramBuilder.createNode(element, nextNodeIndex(erdDiagram, element));
            erdDiagram.updateNode(node);
            patchNodes.add(copyNode(node));
            nodeIdsByElementId.put(element.getId(), node.getId());
        }

        for (SchemaElement element : elements) {
            patchEdges.addAll(replaceEdgesForElement(erdDiagram, element, nodeIdsByElementId));
        }

        return new DiagramData(patchNodes, patchEdges);
    }

    private Set<Long> expandUpsertElementIds(Long workspaceId, Collection<Long> requestedIds) {
        if (requestedIds == null || requestedIds.isEmpty()) {
            return Set.of();
        }

        Set<Long> expanded = new LinkedHashSet<>();
        for (Long elementId : requestedIds) {
            if (elementId == null) {
                continue;
            }

            SchemaElement schemaElement = schemaElementRepository.findByIdAndWorkspaceId(elementId, workspaceId).orElse(null);
            if (schemaElement == null) {
                continue;
            }

            expanded.add(schemaElement.getId());
            if (schemaElement instanceof Attribute attribute) {
                Attribute parent = attribute.getParentAttribute();
                while (parent != null) {
                    expanded.add(parent.getId());
                    parent = parent.getParentAttribute();
                }
            }
        }
        return expanded;
    }

    private List<DiagramEdge> replaceEdgesForElement(ErdDiagram erdDiagram, SchemaElement element, Map<Long, String> nodeIdsByElementId) {
        String nodeId = resolveNodeId(element);

        if (element instanceof RelationshipType relationshipType) {
            List<DiagramEdge> replacementEdges = new ArrayList<>(erdDiagramBuilder.createRelationshipEdges(relationshipType, nodeIdsByElementId));
            for (Attribute attribute : relationshipType.getAttributes()) {
                DiagramEdge attributeEdge = erdDiagramBuilder.createAttributeEdge(attribute, nodeIdsByElementId);
                if (attributeEdge != null) {
                    replacementEdges.add(attributeEdge);
                }
            }
            erdDiagram.replaceEdgesConnectedTo(nodeId, replacementEdges);
            return replacementEdges.stream().map(this::copyEdge).toList();
        }

        if (element instanceof Attribute attribute) {
            DiagramEdge edge = erdDiagramBuilder.createAttributeEdge(attribute, nodeIdsByElementId);
            erdDiagram.deleteIncomingEdgesTo(nodeId);
            if (edge != null) {
                erdDiagram.createEdge(edge);
                return List.of(copyEdge(edge));
            }
        }

        return List.of();
    }

    private int nextNodeIndex(ErdDiagram erdDiagram, SchemaElement element) {
        String prefix = switch (element.getEntryType()) {
            case ENTITY -> "entity-";
            case RELATIONSHIP -> "relationship-";
            case ATTRIBUTE -> "attribute-";
            default -> "";
        };

        return (int) erdDiagram.getDiagramData().getNodes().stream()
                .map(DiagramNode::getId)
                .filter(Objects::nonNull)
                .filter(nodeId -> nodeId.startsWith(prefix))
                .count();
    }

    private String resolveNodeId(SchemaElement schemaElement) {
        return switch (schemaElement.getEntryType()) {
            case ENTITY -> "entity-" + schemaElement.getId();
            case RELATIONSHIP -> "relationship-" + schemaElement.getId();
            case ATTRIBUTE -> "attribute-" + schemaElement.getId();
            default -> throw new IllegalArgumentException("Unsupported schema element type");
        };
    }

    private Long extractElementId(String nodeId) {
        int separatorIndex = nodeId.indexOf('-');
        if (separatorIndex < 0 || separatorIndex >= nodeId.length() - 1) {
            return null;
        }

        try {
            return Long.parseLong(nodeId.substring(separatorIndex + 1));
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private DiagramNode copyNode(DiagramNode node) {
        return new DiagramNode(
                node.getId(),
                node.getLabel(),
                node.getNodeType(),
                node.getShape(),
                node.isUnderlineLabel(),
                node.isCanHaveAttributeChildren(),
                node.getX(),
                node.getY(),
                node.getW(),
                node.getH(),
                node.getAttributes(),
                node.getFields()
        );
    }

    private DiagramEdge copyEdge(DiagramEdge edge) {
        return new DiagramEdge(
                edge.getFrom(),
                edge.getTo(),
                edge.getFromField(),
                edge.getToField(),
                edge.getLabel(),
                edge.getType()
        );
    }
}
