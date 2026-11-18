package com.example.ERD_generator.diagram.domain.relational;

import com.example.ERD_generator.support.UnitTest;
import com.example.ERD_generator.diagram.domain.common.DiagramPosition;
import com.example.ERD_generator.diagram.domain.common.DiagramType;
import com.example.ERD_generator.diagram.domain.common.node.DiagramNodeId;
import com.example.ERD_generator.diagram.domain.relational.style.RelationalEdgeStyle;
import com.example.ERD_generator.diagram.domain.relational.style.RelationalNodeShape;
import com.example.ERD_generator.diagram.domain.relational.style.RelationalNodeStylePolicy;
import com.example.ERD_generator.diagram.domain.relational.style.RelationalTableStyle;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@UnitTest
@DisplayName("관계형 다이어그램 도메인 객체")
class RelationalDomainTest {

    @Test
    @DisplayName("새로 만든 관계형 다이어그램은 워크스페이스에 속하고 노드와 엣지가 비어 있다")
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
    @DisplayName("테이블 노드의 이름을 바꾸고 컬럼을 추가·삭제하면 바뀐 이름과 남은 컬럼이 반영된다")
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
    @DisplayName("테이블 스타일은 기본값을 제공하고, 너비가 0이거나 엣지 선 종류가 없으면 스타일을 만들 수 없다")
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
    @DisplayName("관계형 스타일 정책은 테이블 타입과 테이블 모양만 허용한다")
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
