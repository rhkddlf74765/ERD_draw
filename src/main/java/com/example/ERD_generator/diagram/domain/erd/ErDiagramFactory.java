package com.example.ERD_generator.diagram.domain.erd;

import com.example.ERD_generator.diagram.domain.erd.style.ErdNodeStylePolicy;
import com.example.ERD_generator.diagram.domain.common.edge.DiagramEdgeEndpoint;
import com.example.ERD_generator.diagram.domain.common.DiagramFactory;
import com.example.ERD_generator.diagram.domain.erd.layout.ErdNodeSpawnPositionPolicy;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Component
public class ErDiagramFactory
        implements DiagramFactory<ErDiagram> {

    private final ErdNodeStylePolicy stylePolicy;
    private final ErdNodeSpawnPositionPolicy spawnPositionPolicy;

    public ErDiagramFactory(
            ErdNodeStylePolicy stylePolicy
    ) {
        this(
                stylePolicy,
                new ErdNodeSpawnPositionPolicy()
        );
    }

    @Autowired
    public ErDiagramFactory(
            ErdNodeStylePolicy stylePolicy,
            ErdNodeSpawnPositionPolicy spawnPositionPolicy
    ) {
        this.stylePolicy =
                Objects.requireNonNull(stylePolicy);

        this.spawnPositionPolicy =
                Objects.requireNonNull(spawnPositionPolicy);
    }

    @Override
    public ErDiagram create(Long workspaceId) {
        Objects.requireNonNull(workspaceId);

        ErDiagramGraph graph =
                new ErDiagramGraph(
                        new ArrayList<>(),
                        new ArrayList<>(),
                        stylePolicy,
                        new SchemaDiagramBinding(),
                        spawnPositionPolicy
                );

        return new ErDiagram(
                workspaceId,
                graph
        );
    }

    public ErDiagram restore(
            ErDiagramRestoreState state
    ) {
        Objects.requireNonNull(state);

        List<ErDiagramNode> nodes =
                state.nodes()
                        .stream()
                        .map(node ->
                                new ErDiagramNode(
                                        node.id(),
                                        node.nodeType(),
                                        node.label(),
                                        node.position(),
                                        node.style(),
                                        node.identifier()
                                )
                        )
                        .toList();

        List<ErDiagramEdge> edges =
                state.edges()
                        .stream()
                        .map(edge ->
                                new ErDiagramEdge(
                                        edge.id(),
                                        edge.sourceNodeId(),
                                        edge.targetNodeId(),
                                        edge.direction(),
                                        edge.labels(),
                                        edge.style(),
                                        endpointOrEmpty(
                                                edge.sourceEndpoint()
                                        ),
                                        endpointOrEmpty(
                                                edge.targetEndpoint()
                                        )
                                )
                        )
                        .toList();

        SchemaDiagramBinding binding =
                SchemaDiagramBinding.restore(
                        state.bindings()
                );

        ErDiagramGraph graph =
                new ErDiagramGraph(
                        nodes,
                        edges,
                        stylePolicy,
                        binding,
                        state.customStyles(),
                        spawnPositionPolicy
                );

        return new ErDiagram(
                state.id(),
                state.workspaceId(),
                state.createdAt(),
                state.updatedAt(),
                graph
        );
    }

    private DiagramEdgeEndpoint endpointOrEmpty(
            DiagramEdgeEndpoint endpoint
    ) {
        if (endpoint == null) {
            return DiagramEdgeEndpoint.empty();
        }

        return endpoint;
    }

}
