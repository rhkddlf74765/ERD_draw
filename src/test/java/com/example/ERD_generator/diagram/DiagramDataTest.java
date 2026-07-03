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
    @DisplayName("constructor keeps provided node and edge lists")
    void constructor_keepsProvidedCollectionsAndReflectsMutations() {
        List<DiagramNode> nodes = new ArrayList<>();
        List<DiagramEdge> edges = new ArrayList<>();
        nodes.add(new DiagramNode("n1", "Entity A", null, null, false, false, 1.0, 2.0, 3.0, 4.0, List.of("id")));
        edges.add(new DiagramEdge("n1", "n2", "rel", "association"));

        DiagramData diagramData = new DiagramData(nodes, edges);
        nodes.clear();
        edges.clear();

        assertThat(diagramData.getNodes()).isEmpty();
        assertThat(diagramData.getEdges()).isEmpty();
    }

    @Test
    @DisplayName("constructor exposes provided node and edge list references")
    void constructor_exposesProvidedCollections() {
        List<DiagramNode> nodes = new ArrayList<>();
        List<DiagramEdge> edges = new ArrayList<>();

        DiagramData diagramData = new DiagramData(nodes, edges);

        assertThat(diagramData.getNodes()).isSameAs(nodes);
        assertThat(diagramData.getEdges()).isSameAs(edges);
    }

    @Test
    @DisplayName("empty returns empty nodes and edges")
    void empty_returnsEmptyCollections() {
        DiagramData empty = DiagramData.empty();

        assertThat(empty.getNodes()).isEmpty();
        assertThat(empty.getEdges()).isEmpty();
    }
}
