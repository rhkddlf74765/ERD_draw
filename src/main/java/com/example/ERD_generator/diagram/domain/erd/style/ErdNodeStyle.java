package com.example.ERD_generator.diagram.domain.erd.style;

import com.example.ERD_generator.diagram.domain.common.style.NodeStyle;
import com.example.ERD_generator.diagram.domain.erd.ErdNodeType;

import java.util.Objects;

public record ErdNodeStyle(
        ErdNodeShape shape,
        String fillColor,
        String borderColor,
        double width,
        double height
) implements NodeStyle<ErdNodeShape> {

    public ErdNodeStyle {
        Objects.requireNonNull(shape);
        Objects.requireNonNull(fillColor);
        Objects.requireNonNull(borderColor);

        if (fillColor.isBlank() || borderColor.isBlank()) {
            throw new IllegalArgumentException(
                    "Color must not be blank."
            );
        }

        if (!Double.isFinite(width)
                || !Double.isFinite(height)
                || width <= 0
                || height <= 0) {

            throw new IllegalArgumentException(
                    "Node size must be positive and finite."
            );
        }
    }


    public static ErdNodeStyle defaultOf(
            ErdNodeType type
    ) {
        return switch (type) {

            case ENTITY -> new ErdNodeStyle(
                    ErdNodeShape.defaultOf(type),
                    "#FFFFFF",
                    "#000000",
                    120,
                    60
            );

            case ATTRIBUTE -> new ErdNodeStyle(
                    ErdNodeShape.defaultOf(type),
                    "#FFFFFF",
                    "#000000",
                    100,
                    50
            );

            case RELATIONSHIP -> new ErdNodeStyle(
                    ErdNodeShape.defaultOf(type),
                    "#FFFFFF",
                    "#000000",
                    100,
                    60
            );
        };
    }

    @Override
    public ErdNodeShape shape() {
        return shape;
    }
}
