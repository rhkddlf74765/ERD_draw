package com.example.ERD_generator.diagram.domain.common.view;

import com.example.ERD_generator.diagram.domain.common.style.NodeStyle;

import java.util.Objects;

public record DiagramNodeStyleView(
        String shape,
        String fillColor,
        String borderColor,
        double width,
        double height
) {

    public static DiagramNodeStyleView from(
            NodeStyle<?> style
    ) {
        Objects.requireNonNull(style);

        return new DiagramNodeStyleView(
                style.shape().toString(),
                style.fillColor(),
                style.borderColor(),
                style.width(),
                style.height()
        );
    }
}