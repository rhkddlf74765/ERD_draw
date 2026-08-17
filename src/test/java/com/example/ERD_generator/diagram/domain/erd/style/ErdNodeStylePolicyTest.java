package com.example.ERD_generator.diagram.domain.erd.style;

import com.example.ERD_generator.diagram.domain.erd.ErdNodeType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ErdNodeStylePolicyTest {

    private final ErdNodeStylePolicy policy = new ErdNodeStylePolicy();

    @Test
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
    void shouldProvideAllowedShapesForEverySupportedNodeType() {
        assertThat(policy.supportedTypes())
                .allSatisfy(type ->
                        assertThat(policy.allowedShapesOf(type)).isNotEmpty()
                );
    }
}
