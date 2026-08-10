package com.example.ERD_generator.diagram.domain.erd;

import com.example.ERD_generator.ERDEngine.result.SchemaMutationResult;
import com.example.ERD_generator.diagram.application.port.in.result.DiagramStructureChanged;
import com.example.ERD_generator.diagram.domain.common.DiagramType;
import com.example.ERD_generator.diagram.domain.common.node.DiagramNodeId;
import com.example.ERD_generator.diagram.domain.erd.change.ErdNodeStyleChange;
import com.example.ERD_generator.diagram.domain.common.WorkSpaceDiagram;
import com.example.ERD_generator.diagram.domain.erd.style.ErdNodeShape;
import com.example.ERD_generator.diagram.domain.erd.style.ErdNodeStyle;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class ErDiagram
        extends WorkSpaceDiagram<ErDiagramGraph> {

    ErDiagram(Long id, Long workspaceId, LocalDateTime createdAt, LocalDateTime updatedAt, ErDiagramGraph graph) {
        super(id, workspaceId, createdAt, updatedAt, graph);
    }

    ErDiagram(
            Long workspaceId,
            ErDiagramGraph graph
    ) {
        super(workspaceId, graph);
    }

    public DiagramStructureChanged syncWithSchemaMutation(
            SchemaMutationResult mutation
    ) {
        Objects.requireNonNull(mutation);

        DiagramStructureChanged changed =
                graph().syncWithSchemaMutation(mutation);

        if (!changed.isEmpty()) {
            touch();
        }

        return changed;
    }

    @Override
    public DiagramType getDiagramType() {
        return DiagramType.ER;
    }

    public void applyCustomStyle(
            ErdNodeType type,
            ErdNodeStyle style
    ) {
        graph().applyCustomStyle(type, style);
        touch();
    }

    public Set<ErdNodeType> supportedNodeTypes() {
        return graph().supportedNodeTypes();
    }

    public Set<ErdNodeShape> allowedNodeShapesOf(
            ErdNodeType type
    ) {
        return graph().allowedShapesOf(type);
    }

    public void changeNodeStyle(
            ErdNodeStyleChange change
    ) {
        graph().changeNodeStyle(
                change.nodeId(),
                change.style()
        );
        touch();
    }

    public List<ErDiagramNode> nodes() {
        return graph()
                .nodes();
    }

    public List<ErDiagramEdge> edges() {
        return graph()
                .edges();
    }

    public Map<Long, DiagramNodeId> bindingMappings() {
        return graph()
                .bindingMappings();
    }

    public Map<ErdNodeType, ErdNodeStyle> customStyleMappings() {
        return graph()
                .customStyleMappings();
    }

}