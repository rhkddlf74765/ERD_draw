package com.example.ERD_generator.diagram.application.service;

import com.example.ERD_generator.support.UnitTest;
import com.example.ERD_generator.diagram.domain.common.DiagramPosition;
import com.example.ERD_generator.diagram.domain.common.node.DiagramNodeId;
import com.example.ERD_generator.diagram.domain.relational.RelationalColumnItem;
import com.example.ERD_generator.diagram.domain.relational.RelationalDiagram;
import com.example.ERD_generator.diagram.domain.relational.RelationalDiagramFactory;
import com.example.ERD_generator.diagram.domain.relational.RelationalNodeType;
import com.example.ERD_generator.diagram.domain.relational.RelationalTableNode;
import com.example.ERD_generator.diagram.domain.relational.style.RelationalNodeStylePolicy;
import com.example.ERD_generator.diagram.domain.relational.style.RelationalTableStyle;
import com.example.ERD_generator.diagram.domain.relational.view.RelationalDiagramView;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@UnitTest
@DisplayName("관계형 다이어그램 화면 데이터 조립")
class RelationalDiagramViewAssemblerTest {

    @Test
    @DisplayName("관계형 다이어그램 화면 데이터에는 테이블의 위치와 컬럼 정보가 순서대로 담긴다")
    void shouldExposeTableColumnsInRelationalDiagramView() {
        RelationalDiagram diagram = new RelationalDiagramFactory(
                new RelationalNodeStylePolicy()
        ).create(1L);
        RelationalTableNode table = new RelationalTableNode(
                DiagramNodeId.of("rel-table-10"),
                "Customer",
                new DiagramPosition(120, 80),
                RelationalTableStyle.defaultOf(RelationalNodeType.TABLE)
        );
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
        diagram.addTable(table);

        RelationalDiagramView view = new RelationalDiagramViewAssembler().toView(diagram);

        assertThat(view.nodes())
                .singleElement()
                .satisfies(node -> {
                    assertThat(node.id()).isEqualTo("rel-table-10");
                    assertThat(node.name()).isEqualTo("Customer");
                    assertThat(node.x()).isEqualTo(120);
                    assertThat(node.y()).isEqualTo(80);
                    assertThat(node.columns())
                            .extracting("schemaId", "name", "dataType", "primaryKey", "foreignKey", "nullable")
                            .containsExactly(
                                    org.assertj.core.groups.Tuple.tuple(100L, "id", "BIGINT", true, false, false),
                                    org.assertj.core.groups.Tuple.tuple(200L, "email", "VARCHAR", false, false, true)
                            );
                });
    }
}
