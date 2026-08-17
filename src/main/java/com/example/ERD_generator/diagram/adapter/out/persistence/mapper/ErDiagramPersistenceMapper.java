package com.example.ERD_generator.diagram.adapter.out.persistence.mapper;

import com.example.ERD_generator.diagram.adapter.out.persistence.document.erd.*;
import com.example.ERD_generator.diagram.adapter.out.persistence.entity.DiagramJpaEntity;
import com.example.ERD_generator.diagram.adapter.out.persistence.entity.DiagramPersistenceType;
import com.example.ERD_generator.diagram.domain.common.node.DiagramNodeId;
import com.example.ERD_generator.diagram.domain.common.view.*;
import com.example.ERD_generator.diagram.domain.erd.ErDiagram;
import com.example.ERD_generator.diagram.domain.erd.ErDiagramFactory;
import com.example.ERD_generator.diagram.domain.erd.ErDiagramRestoreState;
import com.example.ERD_generator.diagram.domain.erd.ErdNodeType;
import com.example.ERD_generator.diagram.domain.erd.style.ErdNodeStyle;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Component
public class ErDiagramPersistenceMapper {

    private final ObjectMapper objectMapper;
    private final ErdNodeDocumentMapper nodeMapper;
    private final ErdEdgeDocumentMapper edgeMapper;
    private final ErDiagramFactory diagramFactory;

    public ErDiagramPersistenceMapper(
            ObjectMapper objectMapper,
            ErdNodeDocumentMapper nodeMapper,
            ErdEdgeDocumentMapper edgeMapper,
            ErDiagramFactory diagramFactory
    ) {
        this.objectMapper =
                Objects.requireNonNull(objectMapper);

        this.nodeMapper =
                Objects.requireNonNull(nodeMapper);

        this.edgeMapper =
                Objects.requireNonNull(edgeMapper);

        this.diagramFactory =
                Objects.requireNonNull(diagramFactory);
    }

    public DiagramJpaEntity toEntity(
            ErDiagram diagram
    ) {
        Objects.requireNonNull(diagram);

        ErDiagramGraphDocument graphDocument =
                toGraphDocument(diagram);

        return new DiagramJpaEntity(
                diagram.getId(),
                diagram.getWorkspaceId(),
                DiagramPersistenceType.ERD,
                writeDocument(graphDocument),
                diagram.getCreatedAt(),
                diagram.getUpdatedAt()
        );
    }

    private ErDiagramGraphDocument toGraphDocument(
            ErDiagram diagram
    ) {

        List<ErDiagramNodeDocument> nodes =
                diagram.nodes()
                        .stream()
                        .map(nodeMapper::toDocument)
                        .toList();

        List<ErDiagramEdgeDocument> edges =
                diagram.edges()
                        .stream()
                        .map(edgeMapper::toDocument)
                        .toList();

        Map<Long, String> bindings =
                diagram.bindingMappings()
                        .entrySet()
                        .stream()
                        .collect(
                                Collectors.toUnmodifiableMap(
                                        Map.Entry::getKey,
                                        entry ->
                                                entry.getValue().value()
                                )
                        );

        Map<String, ErdNodeStyleDocument> customStyles =
                diagram.customStyleMappings()
                        .entrySet()
                        .stream()
                        .collect(
                                Collectors.toUnmodifiableMap(
                                        entry ->
                                                entry.getKey().name(),

                                        entry ->
                                                nodeMapper.toDocument(
                                                        entry.getValue()
                                                )
                                )
                        );

        return new ErDiagramGraphDocument(
                nodes,
                edges,
                new SchemaDiagramBindingDocument(
                        bindings
                ),
                customStyles
        );
    }

    public ErDiagram toDomain(
            DiagramJpaEntity entity
    ) {
        Objects.requireNonNull(entity);

        validateEntityType(entity);

        ErDiagramGraphDocument graph =
                readDocument(
                        entity.getDocument()
                );

        List<ErDiagramRestoreState.NodeState> nodes =
                graph.nodes()
                        .stream()
                        .map(nodeMapper::toRestoreState)
                        .toList();

        List<ErDiagramRestoreState.EdgeState> edges =
                graph.edges()
                        .stream()
                        .map(edgeMapper::toRestoreState)
                        .toList();

        Map<Long, DiagramNodeId> bindings =
                graph.binding()
                        .bindings()
                        .entrySet()
                        .stream()
                        .collect(
                                Collectors.toUnmodifiableMap(
                                        Map.Entry::getKey,
                                        entry ->
                                                DiagramNodeId.of(
                                                        entry.getValue()
                                                )
                                )
                        );

        Map<ErdNodeType, ErdNodeStyle> customStyles =
                graph.customStyles()
                        .entrySet()
                        .stream()
                        .collect(
                                Collectors.toUnmodifiableMap(
                                        entry ->
                                                ErdNodeType.valueOf(
                                                        entry.getKey()
                                                ),

                                        entry ->
                                                nodeMapper.toDomainStyle(
                                                        entry.getValue()
                                                )
                                )
                        );

        ErDiagramRestoreState state =
                new ErDiagramRestoreState(
                        entity.getId(),
                        entity.getWorkspaceId(),
                        entity.getCreatedAt(),
                        entity.getUpdatedAt(),
                        nodes,
                        edges,
                        bindings,
                        customStyles
                );

        return diagramFactory.restore(
                state
        );
    }

    private void validateEntityType(
            DiagramJpaEntity entity
    ) {
        Objects.requireNonNull(entity);

        if (entity.getDiagramType()
                != DiagramPersistenceType.ERD) {

            throw new IllegalArgumentException(
                    "Diagram entity is not ERD: "
                            + entity.getDiagramType()
            );
        }
    }

    private JsonNode writeDocument(
            ErDiagramGraphDocument document
    ) {
        Objects.requireNonNull(document);

        try {
            return objectMapper.valueToTree(
                    document
            );
        }
        catch (IllegalArgumentException e) {
            throw new IllegalStateException(
                    "Failed to serialize ER diagram document.",
                    e
            );
        }
    }

    private ErDiagramGraphDocument readDocument(
            JsonNode json
    ) {
        Objects.requireNonNull(json);

        if (json.isNull()) {
            throw new IllegalStateException(
                    "ER diagram graph document is null."
            );
        }

        try {
            return objectMapper.treeToValue(
                    json,
                    ErDiagramGraphDocument.class
            );
        }
        catch (JsonProcessingException e) {
            throw new IllegalStateException(
                    "Failed to deserialize ER diagram document.",
                    e
            );
        }
    }

    public void updateEntity(
            DiagramJpaEntity entity,
            ErDiagram diagram
    ) {
        Objects.requireNonNull(entity);
        Objects.requireNonNull(diagram);

        validateEntityType(entity);

        if (!Objects.equals(
                entity.getWorkspaceId(),
                diagram.getWorkspaceId()
        )) {
            throw new IllegalArgumentException(
                    "Workspace id does not match."
            );
        }

        ErDiagramGraphDocument graphDocument =
                toGraphDocument(diagram);

        entity.updateDocument(
                writeDocument(graphDocument),
                diagram.getUpdatedAt()
        );
    }

    public DiagramView toView(JsonNode document) {
        Objects.requireNonNull(document);

        ErDiagramGraphDocument graph =
                readDocument(document);

        List<DiagramNodeView> nodes =
                graph.nodes()
                        .stream()
                        .map(node ->
                                new DiagramNodeView(
                                        node.id(),
                                        node.label(),
                                        node.position().x(),
                                        node.position().y(),
                                        node.nodeType(),
                                        new DiagramNodeStyleView(
                                                node.style().shape(),
                                                node.style().fillColor(),
                                                node.style().borderColor(),
                                                node.style().width(),
                                                node.style().height()
                                        )
                                )
                        )
                        .toList();

        List<DiagramEdgeView> edges =
                graph.edges()
                        .stream()
                        .map(edge ->
                                new DiagramEdgeView(
                                        edge.id(),
                                        edge.sourceNodeId(),
                                        edge.targetNodeId(),
                                        new EdgeLabelView(
                                                edge.labels().source(),
                                                edge.labels().middle(),
                                                edge.labels().target()
                                        ),
                                        edge.direction()
                                )
                        )
                        .toList();

        return new DiagramView(
                nodes,
                edges
        );
    }
}
