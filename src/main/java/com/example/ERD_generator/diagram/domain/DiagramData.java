package com.example.ERD_generator.diagram.domain;

import java.util.ArrayList;
import java.util.List;

/**
 * Diagram의 상태를 외부 객체에 전달하기 위한 값 객체
 * <p>
 *     노드와 엣지를 담는다.
 * </p>
 */
public class DiagramData {

    private final List<DiagramNode> nodes;

    private final List<DiagramEdge> edges;

    public DiagramData(List<DiagramNode> nodes, List<DiagramEdge> edges) {
        this.nodes = nodes;
        this.edges = edges;
    }

    public static DiagramData create(WorkSpaceDiagram diagram) {
        List<DiagramNode> nodes = new ArrayList<>(diagram.getNodes());
        List<DiagramEdge> edges = new ArrayList<>(diagram.getEdges());

        return new DiagramData(nodes, edges);
    }

    public static DiagramData empty() {
        return new DiagramData(List.of(), List.of());
    }

    public List<DiagramNode> getNodes() {
        return nodes;
    }

    public List<DiagramEdge> getEdges() {
        return edges;
    }
}
