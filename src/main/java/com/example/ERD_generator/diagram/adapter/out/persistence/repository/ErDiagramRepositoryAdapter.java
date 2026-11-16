package com.example.ERD_generator.diagram.adapter.out.persistence.repository;

import com.example.ERD_generator.diagram.adapter.out.persistence.entity.ErdDiagramEdgeJpaEntity;
import com.example.ERD_generator.diagram.adapter.out.persistence.entity.ErdDiagramJpaEntity;
import com.example.ERD_generator.diagram.adapter.out.persistence.entity.ErdDiagramNodeJpaEntity;
import com.example.ERD_generator.diagram.adapter.out.persistence.entity.ErdDiagramTypeStyleJpaEntity;
import com.example.ERD_generator.diagram.application.port.in.result.DiagramStructureChanged;
import com.example.ERD_generator.diagram.application.port.out.ErDiagramRepository;
import com.example.ERD_generator.diagram.domain.common.DiagramPosition;
import com.example.ERD_generator.diagram.domain.common.edge.DiagramEdgeEndpoint;
import com.example.ERD_generator.diagram.domain.common.edge.DiagramEdgeId;
import com.example.ERD_generator.diagram.domain.common.edge.EdgeLabels;
import com.example.ERD_generator.diagram.domain.common.node.DiagramNodeId;
import com.example.ERD_generator.diagram.domain.common.view.DiagramView;
import com.example.ERD_generator.diagram.domain.common.view.DiagramViewportView;
import com.example.ERD_generator.diagram.domain.erd.ErDiagram;
import com.example.ERD_generator.diagram.domain.erd.ErDiagramEdge;
import com.example.ERD_generator.diagram.domain.erd.ErDiagramFactory;
import com.example.ERD_generator.diagram.domain.erd.ErDiagramNode;
import com.example.ERD_generator.diagram.domain.erd.ErDiagramRestoreState;
import com.example.ERD_generator.diagram.domain.erd.ErdNodeType;
import com.example.ERD_generator.diagram.domain.erd.style.ErdEdgeStyle;
import com.example.ERD_generator.diagram.domain.erd.style.ErdNodeStyle;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Repository;

@Repository
public class ErDiagramRepositoryAdapter implements ErDiagramRepository {

    private final JpaErdDiagramRepository diagramRepository;
    private final JpaErdDiagramNodeRepository nodeRepository;
    private final JpaErdDiagramEdgeRepository edgeRepository;
    private final JpaErdDiagramTypeStyleRepository typeStyleRepository;
    private final ErDiagramFactory factory;

    public ErDiagramRepositoryAdapter(
            JpaErdDiagramRepository diagramRepository,
            JpaErdDiagramNodeRepository nodeRepository,
            JpaErdDiagramEdgeRepository edgeRepository,
            JpaErdDiagramTypeStyleRepository typeStyleRepository,
            ErDiagramFactory factory
    ) {
        this.diagramRepository = Objects.requireNonNull(diagramRepository);
        this.nodeRepository = Objects.requireNonNull(nodeRepository);
        this.edgeRepository = Objects.requireNonNull(edgeRepository);
        this.typeStyleRepository = Objects.requireNonNull(typeStyleRepository);
        this.factory = Objects.requireNonNull(factory);
    }

    @Override
    public Optional<ErDiagram> findByWorkspaceId(Long workspaceId) {
        Objects.requireNonNull(workspaceId);

        return diagramRepository.findByWorkspaceId(workspaceId)
                .map(this::restore);
    }

    @Override
    public ErDiagram getOrCreateByWorkspaceId(Long workspaceId) {
        Objects.requireNonNull(workspaceId);

        return findByWorkspaceId(workspaceId)
                .orElseGet(() -> factory.create(workspaceId));
    }

    @Override
    public void save(ErDiagram diagram) {
        Objects.requireNonNull(diagram);

        LocalDateTime now = LocalDateTime.now();
        ErdDiagramJpaEntity entity = diagramRepository
                .findByWorkspaceId(diagram.getWorkspaceId())
                .orElseGet(() -> new ErdDiagramJpaEntity(
                        diagram.getWorkspaceId(),
                        now
                ));

        entity.touch(now);
        ErdDiagramJpaEntity saved = diagramRepository.save(entity);

        replaceNodes(saved.getId(), diagram, now);
        replaceEdges(saved.getId(), diagram, now);
    }

    @Override
    public void applyStructureChange(
            Long workspaceId,
            DiagramStructureChanged changed,
            ErDiagram diagram
    ) {
        Objects.requireNonNull(workspaceId);
        Objects.requireNonNull(changed);
        Objects.requireNonNull(diagram);

        if (changed.isEmpty()) {
            return;
        }

        LocalDateTime now = LocalDateTime.now();
        ErdDiagramJpaEntity entity =
                getOrCreateDiagram(workspaceId, now);

        deleteDisconnectedEdges(
                entity.getId(),
                concatIds(
                        changed.disconnectedEdgeIds(),
                        changed.changedEdges()
                                .stream()
                                .map(edge -> edge.id())
                                .toList()
                )
        );
        deleteRemovedNodes(
                entity.getId(),
                changed.removedNodeIds()
        );
        insertChangedNodes(
                entity.getId(),
                diagram,
                changed.addedNodes()
                        .stream()
                        .map(node -> node.id())
                        .toList(),
                now
        );
        updateChangedNodes(
                entity.getId(),
                diagram,
                changed.changedNodes()
                        .stream()
                        .map(node -> node.id())
                        .toList(),
                now
        );
        insertChangedEdges(
                entity.getId(),
                diagram,
                concatIds(
                        changed.connectedEdges()
                                .stream()
                                .map(edge -> edge.id())
                                .toList(),
                        changed.changedEdges()
                                .stream()
                                .map(edge -> edge.id())
                                .toList()
                ),
                now
        );

        entity.touch(now);
        diagramRepository.save(entity);
    }

    @Override
    public Optional<DiagramView> findViewByWorkspaceId(Long workspaceId) {
        Objects.requireNonNull(workspaceId);

        return diagramRepository.findByWorkspaceId(workspaceId)
                .map(entity -> {
                    DiagramView snapshot = restore(entity).snapshot();
                    return new DiagramView(
                            snapshot.nodes(),
                            snapshot.edges(),
                            entity.viewport()
                    );
                });
    }

    @Override
    public void updateNodePosition(
            Long workspaceId,
            DiagramNodeId nodeId,
            DiagramPosition position
    ) {
        Objects.requireNonNull(workspaceId);
        Objects.requireNonNull(nodeId);
        Objects.requireNonNull(position);

        LocalDateTime now = LocalDateTime.now();
        ErdDiagramJpaEntity diagram = requireDiagram(workspaceId);
        ErdDiagramNodeJpaEntity node = nodeRepository
                .findByErdDiagramIdAndNodeId(diagram.getId(), nodeId.value())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Diagram node not found: " + nodeId.value()
                ));

        node.moveTo(position, now);
        diagram.touch(now);

        nodeRepository.save(node);
        diagramRepository.save(diagram);
    }

    @Override
    public void updateViewport(Long workspaceId, DiagramViewportView viewport) {
        Objects.requireNonNull(workspaceId);
        Objects.requireNonNull(viewport);

        ErdDiagramJpaEntity diagram = requireDiagram(workspaceId);
        diagram.changeViewport(viewport, LocalDateTime.now());
        diagramRepository.save(diagram);
    }

    private ErDiagram restore(ErdDiagramJpaEntity entity) {
        List<ErdDiagramNodeJpaEntity> nodeEntities =
                nodeRepository.findAllByErdDiagramId(entity.getId());

        List<ErDiagramRestoreState.NodeState> nodes =
                nodeEntities.stream()
                        .map(this::restoreNode)
                        .toList();

        List<ErDiagramRestoreState.EdgeState> edges =
                edgeRepository.findAllByErdDiagramId(entity.getId())
                        .stream()
                        .map(this::restoreEdge)
                        .toList();

        Map<Long, DiagramNodeId> bindings =
                nodeEntities.stream()
                        .collect(
                                HashMap::new,
                                (map, node) -> map.put(
                                        node.getSchemaElementId(),
                                        DiagramNodeId.of(node.getNodeId())
                                ),
                                HashMap::putAll
                        );

        return factory.restore(
                new ErDiagramRestoreState(
                        entity.getId(),
                        entity.getWorkspaceId(),
                        entity.getCreatedAt(),
                        entity.getUpdatedAt(),
                        nodes,
                        edges,
                        bindings,
                        customTypeStyles(entity.getId())
                )
        );
    }

    private ErDiagramRestoreState.NodeState restoreNode(
            ErdDiagramNodeJpaEntity node
    ) {
        return new ErDiagramRestoreState.NodeState(
                DiagramNodeId.of(node.getNodeId()),
                node.getNodeType(),
                node.getLabel(),
                new DiagramPosition(
                        node.getPositionX(),
                        node.getPositionY()
                ),
                node.style(),
                node.isIdentifier()
        );
    }

    private ErDiagramRestoreState.EdgeState restoreEdge(
            ErdDiagramEdgeJpaEntity edge
    ) {
        return new ErDiagramRestoreState.EdgeState(
                DiagramEdgeId.of(edge.getEdgeId()),
                DiagramNodeId.of(edge.getSourceNodeId()),
                DiagramNodeId.of(edge.getTargetNodeId()),
                edge.getDirection(),
                new EdgeLabels(
                        edge.getLabelSource(),
                        edge.getLabelMiddle(),
                        edge.getLabelTarget()
                ),
                new ErdEdgeStyle(
                        edge.getLineType(),
                        edge.getColor(),
                        edge.getWidth()
                ),
                new DiagramEdgeEndpoint(
                        edge.getSourceCardinality(),
                        edge.getSourceParticipation()
                ),
                new DiagramEdgeEndpoint(
                        edge.getTargetCardinality(),
                        edge.getTargetParticipation()
                )
        );
    }

    private Map<ErdNodeType, ErdNodeStyle> customTypeStyles(
            Long erdDiagramId
    ) {
        Map<ErdNodeType, ErdNodeStyle> styles =
                new EnumMap<>(ErdNodeType.class);

        for (ErdDiagramTypeStyleJpaEntity entity
                : typeStyleRepository.findAllByErdDiagramId(erdDiagramId)) {
            styles.put(
                    entity.getNodeType(),
                    new ErdNodeStyle(
                            entity.getShape(),
                            entity.getFillColor(),
                            entity.getBorderColor(),
                            entity.getWidth(),
                            entity.getHeight()
                    )
            );
        }

        return styles;
    }

    private void replaceNodes(
            Long erdDiagramId,
            ErDiagram diagram,
            LocalDateTime now
    ) {
        Map<String, Long> schemaElementIdsByNodeId =
                schemaElementIdsByNodeId(diagram);

        nodeRepository.deleteAllByErdDiagramId(erdDiagramId);

        List<ErdDiagramNodeJpaEntity> nodes =
                diagram.nodes()
                        .stream()
                        .map(node -> toNodeEntity(
                                erdDiagramId,
                                node,
                                schemaElementIdsByNodeId,
                                now
                        ))
                        .toList();

        nodeRepository.saveAll(nodes);
    }

    private void deleteRemovedNodes(
            Long erdDiagramId,
            List<String> nodeIds
    ) {
        if (nodeIds.isEmpty()) {
            return;
        }

        nodeRepository.deleteByErdDiagramIdAndNodeIdIn(
                erdDiagramId,
                nodeIds
        );
    }

    private void insertChangedNodes(
            Long erdDiagramId,
            ErDiagram diagram,
            List<String> nodeIds,
            LocalDateTime now
    ) {
        if (nodeIds.isEmpty()) {
            return;
        }

        Map<String, Long> schemaElementIdsByNodeId =
                schemaElementIdsByNodeId(diagram);
        Set<String> targetNodeIds =
                Set.copyOf(nodeIds);

        List<ErdDiagramNodeJpaEntity> nodes =
                diagram.nodes()
                        .stream()
                        .filter(node -> targetNodeIds.contains(node.getId().value()))
                        .map(node -> toNodeEntity(
                                erdDiagramId,
                                node,
                                schemaElementIdsByNodeId,
                                now
                        ))
                        .toList();

        nodeRepository.saveAll(nodes);
    }

    private void updateChangedNodes(
            Long erdDiagramId,
            ErDiagram diagram,
            List<String> nodeIds,
            LocalDateTime now
    ) {
        if (nodeIds.isEmpty()) {
            return;
        }

        Map<String, ErDiagramNode> nodesById =
                nodesById(diagram);

        List<ErdDiagramNodeJpaEntity> entities =
                nodeRepository.findAllByErdDiagramIdAndNodeIdIn(
                        erdDiagramId,
                        nodeIds
                );

        for (ErdDiagramNodeJpaEntity entity : entities) {
            ErDiagramNode node =
                    nodesById.get(entity.getNodeId());

            if (node == null) {
                continue;
            }

            entity.changeContent(
                    node.displayName(),
                    node.getPosition(),
                    node.getStyle(),
                    node.isIdentifier(),
                    now
            );
        }

        nodeRepository.saveAll(entities);
    }

    private Map<String, ErDiagramNode> nodesById(
            ErDiagram diagram
    ) {
        Map<String, ErDiagramNode> nodesById =
                new HashMap<>();

        for (ErDiagramNode node : diagram.nodes()) {
            nodesById.put(
                    node.getId().value(),
                    node
            );
        }

        return nodesById;
    }

    private ErdDiagramNodeJpaEntity toNodeEntity(
            Long erdDiagramId,
            ErDiagramNode node,
            Map<String, Long> schemaElementIdsByNodeId,
            LocalDateTime now
    ) {
        String nodeId = node.getId().value();

        return new ErdDiagramNodeJpaEntity(
                erdDiagramId,
                nodeId,
                requireSchemaElementId(nodeId, schemaElementIdsByNodeId),
                node.getNodeType(),
                node.displayName(),
                node.getPosition(),
                node.getStyle(),
                node.isIdentifier(),
                now
        );
    }

    private void replaceEdges(
            Long erdDiagramId,
            ErDiagram diagram,
            LocalDateTime now
    ) {
        edgeRepository.deleteAllByErdDiagramId(erdDiagramId);

        List<ErdDiagramEdgeJpaEntity> edges =
                diagram.edges()
                        .stream()
                        .map(edge -> toEdgeEntity(
                                erdDiagramId,
                                edge,
                                now
                        ))
                        .toList();

        edgeRepository.saveAll(edges);
    }

    private void deleteDisconnectedEdges(
            Long erdDiagramId,
            List<String> edgeIds
    ) {
        if (edgeIds.isEmpty()) {
            return;
        }

        edgeRepository.deleteByErdDiagramIdAndEdgeIdIn(
                erdDiagramId,
                edgeIds
        );
    }

    private void insertChangedEdges(
            Long erdDiagramId,
            ErDiagram diagram,
            List<String> edgeIds,
            LocalDateTime now
    ) {
        if (edgeIds.isEmpty()) {
            return;
        }

        Set<String> targetEdgeIds =
                Set.copyOf(edgeIds);

        List<ErdDiagramEdgeJpaEntity> edges =
                diagram.edges()
                        .stream()
                        .filter(edge -> targetEdgeIds.contains(edge.getId().value()))
                        .map(edge -> toEdgeEntity(
                                erdDiagramId,
                                edge,
                                now
                        ))
                        .toList();

        edgeRepository.saveAll(edges);
    }

    private List<String> concatIds(
            List<String> first,
            List<String> second
    ) {
        if (first.isEmpty()) {
            return second;
        }

        if (second.isEmpty()) {
            return first;
        }

        java.util.ArrayList<String> merged =
                new java.util.ArrayList<>(first.size() + second.size());

        merged.addAll(first);
        merged.addAll(second);

        return List.copyOf(merged);
    }

    private ErdDiagramEdgeJpaEntity toEdgeEntity(
            Long erdDiagramId,
            ErDiagramEdge edge,
            LocalDateTime now
    ) {
        return new ErdDiagramEdgeJpaEntity(
                erdDiagramId,
                edge.getId().value(),
                edge.getSourceNodeId().value(),
                edge.getTargetNodeId().value(),
                edge.getDirection(),
                edge.getLabels().source(),
                edge.getLabels().middle(),
                edge.getLabels().target(),
                edge.getStyle().lineType(),
                edge.getStyle().color(),
                edge.getStyle().width(),
                edge.sourceEndpoint().cardinality(),
                edge.sourceEndpoint().participation(),
                edge.targetEndpoint().cardinality(),
                edge.targetEndpoint().participation(),
                now
        );
    }

    private Map<String, Long> schemaElementIdsByNodeId(ErDiagram diagram) {
        Map<String, Long> result = new HashMap<>();

        diagram.bindingMappings()
                .forEach((schemaElementId, nodeId) ->
                        result.put(nodeId.value(), schemaElementId)
                );

        return result;
    }

    private Long requireSchemaElementId(
            String nodeId,
            Map<String, Long> schemaElementIdsByNodeId
    ) {
        Long schemaElementId = schemaElementIdsByNodeId.get(nodeId);

        if (schemaElementId == null) {
            throw new IllegalStateException(
                    "Schema binding not found for diagram node: " + nodeId
            );
        }

        return schemaElementId;
    }

    private ErdDiagramJpaEntity requireDiagram(Long workspaceId) {
        return diagramRepository.findByWorkspaceId(workspaceId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Diagram not found: " + workspaceId
                ));
    }

    private ErdDiagramJpaEntity getOrCreateDiagram(
            Long workspaceId,
            LocalDateTime now
    ) {
        return diagramRepository.findByWorkspaceId(workspaceId)
                .orElseGet(() ->
                        diagramRepository.save(
                                new ErdDiagramJpaEntity(
                                        workspaceId,
                                        now
                                )
                        )
                );
    }
}
