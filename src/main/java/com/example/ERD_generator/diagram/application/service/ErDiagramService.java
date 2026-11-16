package com.example.ERD_generator.diagram.application.service;

import com.example.ERD_generator.ERDEngine.result.SchemaMutationResult;
import com.example.ERD_generator.diagram.application.port.in.ErDiagramUseCase;
import com.example.ERD_generator.diagram.application.port.in.result.DiagramLayoutRearranged;
import com.example.ERD_generator.diagram.application.port.in.result.DiagramStructureChanged;
import com.example.ERD_generator.diagram.application.port.in.result.NodeMoved;
import com.example.ERD_generator.diagram.application.port.in.result.NodeStyleChanged;
import com.example.ERD_generator.diagram.application.port.out.ErDiagramRepository;
import com.example.ERD_generator.diagram.domain.common.DiagramPosition;
import com.example.ERD_generator.diagram.domain.common.change.NodePositionChange;
import com.example.ERD_generator.diagram.domain.common.layout.DiagramLayoutStrategy;
import com.example.ERD_generator.diagram.domain.common.node.DiagramNodeId;
import com.example.ERD_generator.diagram.domain.common.view.DiagramNodeStyleView;
import com.example.ERD_generator.diagram.domain.common.view.DiagramNodeView;
import com.example.ERD_generator.diagram.domain.common.view.DiagramView;
import com.example.ERD_generator.diagram.domain.common.view.DiagramViewportView;
import com.example.ERD_generator.diagram.domain.erd.ErDiagram;
import com.example.ERD_generator.diagram.domain.erd.change.ErdNodeStyleChange;
import com.example.ERD_generator.diagram.domain.erd.style.ErdNodeShape;
import com.example.ERD_generator.diagram.domain.erd.style.ErdNodeStyle;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Service
@Transactional
public class ErDiagramService
        implements ErDiagramUseCase {

    private final ErDiagramRepository repository;
    private final DiagramLayoutStrategy defaultLayoutStrategy;

    public ErDiagramService(
            ErDiagramRepository repository,
            @Qualifier("erdDefaultLayoutStrategy")
            DiagramLayoutStrategy defaultLayoutStrategy
    ) {
        this.repository =
                Objects.requireNonNull(repository);

        this.defaultLayoutStrategy =
                Objects.requireNonNull(defaultLayoutStrategy);
    }

    @Override
    @Transactional(readOnly = true)
    public DiagramView getDiagram(
            Long workspaceId
    ) {
        return repository.findViewByWorkspaceId(workspaceId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Diagram not found: "
                                        + workspaceId
                        )
                );
    }

    @Override
    public DiagramStructureChanged applySchemaMutation(
            Long workspaceId,
            SchemaMutationResult mutation
    ) {
        Objects.requireNonNull(mutation);

        ErDiagram diagram =
                repository.getOrCreateByWorkspaceId(
                        workspaceId
                );

        DiagramStructureChanged changed =
                diagram.syncWithSchemaMutation(mutation);

        if (!changed.isEmpty()) {
            repository.applyStructureChange(
                    workspaceId,
                    changed,
                    diagram
            );
        }

        return changed;
    }

    @Override
    public NodeMoved moveNode(
            Long workspaceId,
            NodePositionChange change
    ) {
        ErDiagram diagram =
                getDiagramByWorkspaceId(
                        workspaceId
                );

        diagram.moveNode(
                change
        );

        repository.updateNodePosition(
                workspaceId,
                change.nodeId(),
                change.position()
        );

        return NodeMoved.from(
                change
        );
    }

    @Override
    public NodeStyleChanged changeNodeStyle(
            Long workspaceId,
            ErdNodeStyleChange change
    ) {

        Objects.requireNonNull(change);

        ErDiagram diagram =
                getDiagramByWorkspaceId(
                        workspaceId
                );

        diagram.changeNodeStyle(
                change
        );

        repository.save(
                diagram
        );

        return NodeStyleChanged.from(
                change
        );
    }

    @Override
    public DiagramLayoutRearranged rearrangeLayout(
            Long workspaceId
    ) {
        ErDiagram diagram =
                getDiagramByWorkspaceId(
                        workspaceId
                );

        DiagramLayoutRearranged rearranged =
                diagram.rearrangeLayout(
                        defaultLayoutStrategy
                );

        repository.save(
                diagram
        );

        return rearranged;
    }

    @Override
    @Transactional
    public DiagramView saveDiagram(
            Long workspaceId,
            DiagramView view
    ) {
        Objects.requireNonNull(workspaceId);
        Objects.requireNonNull(view);

        ErDiagram diagram =
                getDiagramByWorkspaceId(
                        workspaceId
                );

        for (DiagramNodeView node : view.nodes()) {

            DiagramNodeId nodeId =
                    DiagramNodeId.of(
                            node.id()
                    );

            diagram.moveNode(
                    new NodePositionChange(
                            nodeId,
                            new DiagramPosition(
                                    node.x(),
                                    node.y()
                            )
                    )
            );

            DiagramNodeStyleView style =
                    node.style();

            diagram.changeNodeStyle(
                    new ErdNodeStyleChange(
                            nodeId,
                            new ErdNodeStyle(
                                    ErdNodeShape.valueOf(
                                            style.shape()
                                    ),
                                    style.fillColor(),
                                    style.borderColor(),
                                    style.width(),
                                    style.height()
                            )
                    )
            );
        }

        repository.save(
                diagram
        );

        return diagram.snapshot();
    }

    @Override
    public DiagramViewportView updateViewport(
            Long workspaceId,
            DiagramViewportView request
    ) {
        Objects.requireNonNull(workspaceId);
        Objects.requireNonNull(request);

        repository.updateViewport(
                workspaceId,
                request
        );

        return request;
    }

    private ErDiagram getDiagramByWorkspaceId(
            Long workspaceId
    ) {

        Objects.requireNonNull(workspaceId);

        return repository
                .findByWorkspaceId(workspaceId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Diagram not found: "
                                        + workspaceId
                        )
                );
    }
}
