package com.example.ERD_generator.diagram;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.ERD_generator.diagram.domain.DiagramData;
import com.example.ERD_generator.diagram.domain.DiagramEdge;
import com.example.ERD_generator.diagram.domain.DiagramNode;
import com.example.ERD_generator.diagram.domain.ErdDiagram;
import com.example.ERD_generator.user.workSpace.WorkSpace;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class WorkSpaceDiagramTest {

    @Test
    @DisplayName("setDiagramData binds nodes and edges to the diagram")
    void setDiagramData_bindsNodesAndEdgesToDiagram() {
        ErdDiagram diagram = new ErdDiagram();
        WorkSpace workSpace = new WorkSpace("Workspace A", false);
        diagram.setWorkspace(workSpace);

        DiagramNode node = new DiagramNode("n1", "Entity A", DiagramNodeType.ENTITY, DiagramShape.ROUNDED_RECTANGLE, false, false, 10.0, 20.0, 30.0, 40.0, List.of("id"));
        DiagramEdge edge = new DiagramEdge("n1", "n2", "rel", "association");
        List<DiagramNode> nodes = new ArrayList<>();
        nodes.add(node);
        nodes.add(null);
        List<DiagramEdge> edges = new ArrayList<>();
        edges.add(edge);
        edges.add(null);

        diagram.setDiagramData(new DiagramData(nodes, edges));

        assertThat(diagram.getDiagramData().getNodes()).containsExactly(node);
        assertThat(diagram.getDiagramData().getEdges()).containsExactly(edge);
        assertThat(node.getDiagram()).isSameAs(diagram);
        assertThat(edge.getDiagram()).isSameAs(diagram);
        assertThat(diagram.getWorkspaceId()).isNull();
    }

    @Test
    @DisplayName("setDiagramData null clears current nodes and edges")
    void setDiagramData_nullClearsDiagram() {
        ErdDiagram diagram = new ErdDiagram();
        diagram.setDiagramData(new DiagramData(
                List.of(new DiagramNode("n1", "Entity A", DiagramNodeType.ENTITY, DiagramShape.ROUNDED_RECTANGLE, false, false, null, null, null, null, null)),
                List.of(new DiagramEdge("n1", "n2", null, null))
        ));

        diagram.setDiagramData(null);

        assertThat(diagram.getDiagramData().getNodes()).isEmpty();
        assertThat(diagram.getDiagramData().getEdges()).isEmpty();
    }

    @Test
    @DisplayName("getWorkspaceId returns the workspace id")
    void getWorkspaceId_returnsWorkspaceId() {
        ErdDiagram diagram = new ErdDiagram();
        WorkSpace workSpace = new WorkSpace("Workspace A", false);
        workSpace.setId(99L);
        diagram.setWorkspace(workSpace);

        assertThat(diagram.getWorkspaceId()).isEqualTo(99L);
    }
}
