package com.example.ERD_generator.diagram.domain.erd.style;

import com.example.ERD_generator.diagram.domain.common.style.EdgeLineType;
import com.example.ERD_generator.diagram.domain.common.style.EdgeStyle;

import java.util.Objects;

public record ErdEdgeStyle(
        EdgeLineType lineType,
        String color,
        double width
) implements EdgeStyle {

    public ErdEdgeStyle {
        Objects.requireNonNull(lineType);
        Objects.requireNonNull(color);

        if (width <= 0) {
            throw new IllegalArgumentException(
                    "Edge width must be greater than 0."
            );
        }
    }

    public static ErdEdgeStyle defaultStyle() {
        return new ErdEdgeStyle(
                EdgeLineType.SOLID,
                "#000000",
                1.0
        );
    }

}
