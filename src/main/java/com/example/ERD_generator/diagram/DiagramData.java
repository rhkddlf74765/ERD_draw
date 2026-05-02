package com.example.ERD_generator.diagram;

import java.util.ArrayList;
import java.util.List;

public class DiagramData {

    private List<DiagramNode> nodes = new ArrayList<>();

    private List<DiagramEdge> edges = new ArrayList<>();

    public DiagramData() {
    }

    public DiagramData(List<DiagramNode> nodes, List<DiagramEdge> edges) {
        this.nodes = nodes == null ? new ArrayList<>() : new ArrayList<>(nodes);
        this.edges = edges == null ? new ArrayList<>() : new ArrayList<>(edges);
    }

    public static DiagramData empty() {
        return new DiagramData(List.of(), List.of());
    }

    public List<DiagramNode> getNodes() {
        return nodes;
    }

    public void setNodes(List<DiagramNode> nodes) {
        this.nodes = nodes == null ? new ArrayList<>() : new ArrayList<>(nodes);
    }

    public List<DiagramEdge> getEdges() {
        return edges;
    }

    public void setEdges(List<DiagramEdge> edges) {
        this.edges = edges == null ? new ArrayList<>() : new ArrayList<>(edges);
    }
}
