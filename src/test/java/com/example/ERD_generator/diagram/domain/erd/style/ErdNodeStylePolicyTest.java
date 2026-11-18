package com.example.ERD_generator.diagram.domain.erd.style;

import com.example.ERD_generator.support.UnitTest;
import com.example.ERD_generator.diagram.domain.erd.ErdNodeType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@UnitTest
@DisplayName("ERD 노드 스타일 정책")
class ErdNodeStylePolicyTest {

    private final ErdNodeStylePolicy policy = new ErdNodeStylePolicy();

    @Test
    @DisplayName("엔티티 노드에는 사각형 스타일을 적용할 수 있다")
    void shouldAllowRectangleStyleForEntityNode() {
        ErdNodeStyle style = new ErdNodeStyle(
                ErdNodeShape.RECTANGLE,
                "#ffffff",
                "#000000",
                120,
                60
        );

        assertThatCode(() -> policy.validate(ErdNodeType.ENTITY, style))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("엔티티 노드에는 마름모 스타일을 적용할 수 없다")
    void shouldRejectDiamondStyleForEntityNode() {
        ErdNodeStyle style = new ErdNodeStyle(
                ErdNodeShape.DIAMOND,
                "#ffffff",
                "#000000",
                120,
                60
        );

        assertThatThrownBy(() -> policy.validate(ErdNodeType.ENTITY, style))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("shape");
    }

    @Test
    @DisplayName("지원하는 모든 노드 타입에는 허용된 모양이 하나 이상 있다")
    void shouldProvideAllowedShapesForEverySupportedNodeType() {
        assertThat(policy.supportedTypes())
                .allSatisfy(type ->
                        assertThat(policy.allowedShapesOf(type)).isNotEmpty()
                );
    }
}
