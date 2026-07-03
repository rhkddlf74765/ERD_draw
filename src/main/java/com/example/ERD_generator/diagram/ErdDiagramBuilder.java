package com.example.ERD_generator.diagram;

import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.diagram.domain.DiagramData;
import com.example.ERD_generator.diagram.domain.DiagramEdge;
import com.example.ERD_generator.diagram.domain.DiagramNode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class ErdDiagramBuilder {

    private final ErdDiagramLayout layout;
    private final ErdDiagramNodeFactory nodeFactory;
    private final ErdDiagramEdgeFactory edgeFactory;

    public DiagramData build(SchemaElement element, int order) {
        DiagramNode node = createNode(element, order);
        List<DiagramEdge> edges = createEdges(element);
        return new DiagramData(List.of(node), edges);
    }

    public DiagramNode createNode(SchemaElement element, int order) {
        DiagramPosition position = layout.positionOf(element, order);
        return nodeFactory.create(element, position);
    }

    public List<DiagramEdge> createEdges(SchemaElement element) {
        return edgeFactory.create(element);
    }
}
