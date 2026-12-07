package com.example.ERD_generator.diagram.domain.relational.style;

import com.example.ERD_generator.diagram.domain.common.style.NodeStyle;
import com.example.ERD_generator.diagram.domain.relational.RelationalNodeType;

import java.util.Objects;

public record RelationalTableStyle(
        RelationalNodeShape shape,
        String headerBackgroundColor,
        String headerTextColor,
        String bodyBackgroundColor,
        String bodyTextColor,
        String borderColor,
        double width,
        double headerHeight,
        double rowHeight
) implements NodeStyle<RelationalNodeShape> {

    public RelationalTableStyle {
        Objects.requireNonNull(shape);

        if (width <= 0
                || headerHeight <= 0
                || rowHeight <= 0) {
            throw new IllegalArgumentException(
                    "Style size must be greater than 0."
            );
        }
    }

    public static RelationalTableStyle defaultOf(
            RelationalNodeType type
    ) {
        return new RelationalTableStyle(
                RelationalNodeShape.defaultOf(type),
                "#EAEAEA",
                "#111111",
                "#FFFFFF",
                "#222222",
                "#555555",
                240,
                40,
                32
        );
    }

    @Override
    public String fillColor() {
        return bodyBackgroundColor;
    }

    @Override
    public double height() {
        return headerHeight + rowHeight;
    }
}
