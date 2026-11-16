package com.example.ERD_generator.diagram.domain.common.view;

public record DiagramViewportView(
        double x,
        double y,
        double width,
        double height
) {

    public static final DiagramViewportView DEFAULT =
            new DiagramViewportView(0.0, 0.0, 960.0, 540.0);

    public DiagramViewportView {
        if (!Double.isFinite(x)
                || !Double.isFinite(y)
                || !Double.isFinite(width)
                || !Double.isFinite(height)
                || width <= 0.0
                || height <= 0.0) {
            throw new IllegalArgumentException(
                    "Diagram viewport must be finite and positive."
            );
        }
    }
}
