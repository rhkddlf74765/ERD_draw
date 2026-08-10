package com.example.ERD_generator.diagram.domain.common;

import com.example.ERD_generator.diagram.application.port.in.result.DiagramLayoutRearranged;
import com.example.ERD_generator.diagram.domain.common.change.NodePositionChange;
import com.example.ERD_generator.diagram.domain.common.graph.AbstractDiagramGraph;

import com.example.ERD_generator.diagram.domain.common.layout.DiagramLayoutResult;
import com.example.ERD_generator.diagram.domain.common.layout.DiagramLayoutStrategy;
import com.example.ERD_generator.diagram.domain.common.view.DiagramView;

import java.time.LocalDateTime;
import java.util.*;

public abstract class WorkSpaceDiagram<G extends AbstractDiagramGraph> {

    private Long id;

    private Long workspaceId;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    private G graph;

    protected WorkSpaceDiagram(
            Long workspaceId,
            G graph
    ) {
        this(
                null,
                workspaceId,
                LocalDateTime.now(),
                LocalDateTime.now(),
                graph
        );
    }

    protected WorkSpaceDiagram(
            Long id,
            Long workspaceId,
            LocalDateTime createdAt,
            LocalDateTime updatedAt,
            G graph
    ) {
        this.id = id;
        this.workspaceId = Objects.requireNonNull(workspaceId);
        this.createdAt = Objects.requireNonNull(createdAt);
        this.updatedAt = Objects.requireNonNull(updatedAt);
        this.graph = Objects.requireNonNull(graph);
    }

    /**
     * 스타일의 기본 값으로 현재 존재하는 모든 노드들을 변경하고 싶을 때 사용한다.
     */
    public final void applyDefaultStyle() {
        graph.applyDefaultStyle();
        touch();
    }

    public final DiagramLayoutRearranged rearrangeLayout(DiagramLayoutStrategy strategy) {

        Objects.requireNonNull(strategy);

        DiagramLayoutResult appliedResult =
                graph().rearrangeLayout(strategy);

        touch();

        return DiagramLayoutRearranged.from(
                appliedResult
        );
    }

    public final void moveNode(
            NodePositionChange change
    ) {

        Objects.requireNonNull(change);

        graph.moveNode(
                change.nodeId(),
                change.position()
        );
        touch();
    }

    public final DiagramView snapshot() {
        return DiagramView.from(graph);
    }

    protected final void touch() {
        updatedAt = LocalDateTime.now();
    }

    public abstract DiagramType getDiagramType();

    public final Long getId() {
        return id;
    }

    public final Long getWorkspaceId() {
        return workspaceId;
    }

    public final LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public final LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    protected final G graph() {
        return graph;
    }

}