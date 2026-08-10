package com.example.ERD_generator.diagram.domain.relational;

import com.example.ERD_generator.diagram.domain.common.DiagramPosition;
import com.example.ERD_generator.diagram.domain.common.DiagramType;
import com.example.ERD_generator.diagram.domain.common.node.DiagramNodeId;
import com.example.ERD_generator.diagram.domain.relational.style.RelationalEdgeStyle;
import com.example.ERD_generator.diagram.domain.relational.style.RelationalNodeShape;
import com.example.ERD_generator.diagram.domain.relational.style.RelationalNodeStylePolicy;
import com.example.ERD_generator.diagram.domain.relational.style.RelationalTableStyle;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RelationalDomainTest {

    @Test
    void factoryCreatesEmptyRelationalDiagram() {
        RelationalDiagram diagram = new RelationalDiagramFactory(
                new RelationalNodeStylePolicy()
        ).create(5L);

        assertThat(diagram.getWorkspaceId()).isEqualTo(5L);
        assertThat(diagram.getDiagramType()).isEqualTo(DiagramType.RELATIONAL);
        assertThat(diagram.snapshot().nodes()).isEmpty();
        assertThat(diagram.snapshot().edges()).isEmpty();
    }

    @Test
    void tableNodeManagesNameAndColumns() {
        RelationalTableNode table = new RelationalTableNode(
                DiagramNodeId.of("table-1"), "member", DiagramPosition.ORIGIN,
                RelationalTableStyle.defaultOf(RelationalNodeType.TABLE)
        );
        RelationalColumnItem id = new RelationalColumnItem(
                1L, "id", "BIGINT", true, false, false
        );
        RelationalColumnItem email = new RelationalColumnItem(
                2L, "email", "VARCHAR", false, false, false
        );

        table.addColumn(id);
        table.addColumn(email);
        table.rename("user_account");
        table.removeColumn(1L);

        assertThat(table.displayName()).isEqualTo("user_account");
        assertThat(table.getColumns()).containsExactly(email);
    }

    @Test
    void relationalStylesProvideDefaultsAndValidateDimensions() {
        RelationalTableStyle style = RelationalTableStyle.defaultOf(RelationalNodeType.TABLE);

        assertThat(style.shape()).isEqualTo(RelationalNodeShape.TABLE);
        assertThat(style.width()).isEqualTo(240);
        assertThatThrownBy(() -> new RelationalTableStyle(
                RelationalNodeShape.TABLE,
                "#eee", "#111", "#fff", "#222", "#555",
                0, 40, 32
        )).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RelationalEdgeStyle(null, "#000", 1))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void stylePolicySupportsOnlyTableShape() {
        RelationalNodeStylePolicy policy = new RelationalNodeStylePolicy();

        assertThat(policy.supportedTypes()).containsExactly(RelationalNodeType.TABLE);
        assertThat(policy.allowedShapesOf(RelationalNodeType.TABLE))
                .containsExactly(RelationalNodeShape.TABLE);
        policy.validate(
                RelationalNodeType.TABLE,
                RelationalTableStyle.defaultOf(RelationalNodeType.TABLE)
        );
    }
}
