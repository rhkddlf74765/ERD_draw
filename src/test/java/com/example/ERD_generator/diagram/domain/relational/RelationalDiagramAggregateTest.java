package com.example.ERD_generator.diagram.domain.relational;

import com.example.ERD_generator.diagram.domain.common.DiagramPosition;
import com.example.ERD_generator.diagram.domain.common.change.NodePositionChange;
import com.example.ERD_generator.diagram.domain.common.edge.DiagramEdgeId;
import com.example.ERD_generator.diagram.domain.common.edge.EdgeDirection;
import com.example.ERD_generator.diagram.domain.common.edge.EdgeLabels;
import com.example.ERD_generator.diagram.domain.common.node.DiagramNodeId;
import com.example.ERD_generator.diagram.domain.relational.style.RelationalEdgeStyle;
import com.example.ERD_generator.diagram.domain.relational.style.RelationalNodeShape;
import com.example.ERD_generator.diagram.domain.relational.style.RelationalNodeStylePolicy;
import com.example.ERD_generator.diagram.domain.relational.style.RelationalTableStyle;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RelationalDiagramAggregateTest {

    @Test
    void shouldMoveTableNodeThroughAggregateBoundary() {
        DiagramNodeId tableId = DiagramNodeId.of("customer-table");
        RelationalTableNode table = tableNode(tableId, "customer");
        RelationalDiagram diagram = diagramWith(List.of(table));
        DiagramPosition destination = new DiagramPosition(300, 200);

        diagram.moveNode(new NodePositionChange(tableId, destination));

        assertThat(table.getPosition()).isEqualTo(destination);
    }

    @Test
    void shouldApplyDefaultStyleToEveryTableNode() {
        RelationalTableNode first = tableNode(DiagramNodeId.of("first"), "customer");
        RelationalTableNode second = tableNode(DiagramNodeId.of("second"), "order");
        RelationalTableStyle customStyle = new RelationalTableStyle(
                RelationalNodeShape.TABLE,
                "#111111",
                "#ffffff",
                "#222222",
                "#ffffff",
                "#333333",
                300,
                50,
                40
        );
        first.applyStyle(customStyle);
        second.applyStyle(customStyle);
        RelationalDiagram diagram = diagramWith(List.of(first, second));

        diagram.applyDefaultStyle();

        RelationalTableStyle defaultStyle = RelationalTableStyle.defaultOf(
                RelationalNodeType.TABLE
        );
        assertThat(List.of(first, second))
                .allSatisfy(table ->
                        assertThat(table.getStyle()).isEqualTo(defaultStyle)
                );
    }

    @Test
    void shouldRemoveColumnBySchemaIdentifier() {
        RelationalTableNode table = tableNode(DiagramNodeId.of("customer"), "customer");
        RelationalColumnItem idColumn = new RelationalColumnItem(
                100L, "id", "BIGINT", true, false, false
        );
        RelationalColumnItem emailColumn = new RelationalColumnItem(
                200L, "email", "VARCHAR", false, false, false
        );
        table.addColumn(idColumn);
        table.addColumn(emailColumn);

        table.removeColumn(100L);

        assertThat(table.getColumns()).containsExactly(emailColumn);
    }

    @Test
    void shouldAddTableNodeAndForeignKeyEdgeThroughRelationalDiagramBoundary() {
        RelationalDiagram diagram = diagramWith(List.of());
        RelationalTableNode customer = tableNode(DiagramNodeId.of("customer"), "customer");
        RelationalTableNode order = tableNode(DiagramNodeId.of("order"), "orders");

        diagram.addTable(customer);
        diagram.addTable(order);
        diagram.addForeignKey(new RelationalDiagramEdge(
                DiagramEdgeId.of("order-customer-fk"),
                DiagramNodeId.of("order"),
                DiagramNodeId.of("customer"),
                EdgeDirection.SOURCE_TO_TARGET,
                new EdgeLabels(null, "customer_id", null),
                RelationalEdgeStyle.defaultStyle()
        ));

        assertThat(diagram.tableNodes()).containsExactly(customer, order);
        assertThat(diagram.edges())
                .singleElement()
                .satisfies(edge -> {
                    assertThat(edge.getSourceNodeId()).isEqualTo(DiagramNodeId.of("order"));
                    assertThat(edge.getTargetNodeId()).isEqualTo(DiagramNodeId.of("customer"));
                });
    }

    @Test
    void shouldRejectForeignKeyEdgeWhenReferencedTableNodeDoesNotExist() {
        RelationalDiagram diagram = diagramWith(List.of(
                tableNode(DiagramNodeId.of("order"), "orders")
        ));

        assertThatThrownBy(() -> diagram.addForeignKey(new RelationalDiagramEdge(
                DiagramEdgeId.of("missing-fk"),
                DiagramNodeId.of("order"),
                DiagramNodeId.of("missing"),
                EdgeDirection.SOURCE_TO_TARGET,
                EdgeLabels.EMPTY,
                RelationalEdgeStyle.defaultStyle()
        )))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Node not found");
    }

    @Test
    void shouldKeepRelationalColumnsInsideTableNodeInsteadOfCreatingColumnNodes() {
        RelationalTableNode table = tableNode(DiagramNodeId.of("customer"), "customer");
        table.addColumn(new RelationalColumnItem(
                100L,
                "id",
                "BIGINT",
                true,
                false,
                false
        ));
        table.addColumn(new RelationalColumnItem(
                200L,
                "email",
                "VARCHAR",
                false,
                false,
                true
        ));

        RelationalDiagram diagram = diagramWith(List.of());
        diagram.addTable(table);

        assertThat(diagram.tableNodes()).hasSize(1);
        assertThat(diagram.tableNodes().getFirst().getColumns())
                .extracting(RelationalColumnItem::name)
                .containsExactly("id", "email");
    }

    @Test
    void shouldRecognizeConnectedTableNodesRegardlessOfOrder() {
        DiagramNodeId customerId = DiagramNodeId.of("customer");
        DiagramNodeId orderId = DiagramNodeId.of("order");
        RelationalDiagramEdge edge = new RelationalDiagramEdge(
                DiagramEdgeId.of("fk-edge"),
                customerId,
                orderId,
                EdgeDirection.SOURCE_TO_TARGET,
                EdgeLabels.EMPTY,
                RelationalEdgeStyle.defaultStyle()
        );

        assertThat(edge.connects(customerId, orderId)).isTrue();
        assertThat(edge.connects(orderId, customerId)).isTrue();
    }

    @Test
    void shouldRejectMoveWhenTableNodeDoesNotExist() {
        RelationalDiagram diagram = diagramWith(List.of());

        assertThatThrownBy(() -> diagram.moveNode(
                new NodePositionChange(
                        DiagramNodeId.of("missing"),
                        DiagramPosition.ORIGIN
                )
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Node not found");
    }

    private RelationalDiagram diagramWith(List<RelationalTableNode> tables) {
        RelationalDiagramGraph graph = new RelationalDiagramGraph(
                tables,
                List.of(),
                new RelationalNodeStylePolicy()
        );
        return new RelationalDiagram(1L, graph);
    }

    private RelationalTableNode tableNode(DiagramNodeId id, String name) {
        return new RelationalTableNode(
                id,
                name,
                DiagramPosition.ORIGIN,
                RelationalTableStyle.defaultOf(RelationalNodeType.TABLE)
        );
    }
}
