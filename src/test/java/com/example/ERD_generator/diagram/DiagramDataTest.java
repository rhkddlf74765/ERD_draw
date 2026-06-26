package com.example.ERD_generator.diagram;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;

import com.example.ERD_generator.diagram.domain.DiagramData;
import com.example.ERD_generator.diagram.domain.DiagramEdge;
import com.example.ERD_generator.diagram.domain.DiagramNode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DiagramDataTest {

    @Test
    @DisplayName("constructor defensively copies node and edge lists")
    void constructor_defensiveCopiesCollections() {
        List<DiagramNode> nodes = new ArrayList<>();
        List<DiagramEdge> edges = new ArrayList<>();
        nodes.add(new DiagramNode("n1", "Entity A", null, null, false, false, 1.0, 2.0, 3.0, 4.0, List.of("id")));
        edges.add(new DiagramEdge("n1", "n2", "rel", "association"));

        DiagramData diagramData = new DiagramData(nodes, edges);
        nodes.clear();
        edges.clear();

        assertThat(diagramData.getNodes()).hasSize(1);
        assertThat(diagramData.getEdges()).hasSize(1);
    }

    @Test
    @DisplayName("setters convert null to empty lists")
    void setters_nullBecomeEmptyLists() {
        DiagramData diagramData = new DiagramData();

        diagramData.setNodes(null);
        diagramData.setEdges(null);

        assertThat(diagramData.getNodes()).isEmpty();
        assertThat(diagramData.getEdges()).isEmpty();
    }

    @Test
    @DisplayName("empty returns empty nodes and edges")
    void empty_returnsEmptyCollections() {
        DiagramData empty = DiagramData.empty();

        assertThat(empty.getNodes()).isEmpty();
        assertThat(empty.getEdges()).isEmpty();
    }
}
