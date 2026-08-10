package com.example.ERD_generator.diagram.domain.common;

import java.util.Objects;

public record DiagramPosition(
        double x,
        double y
) {

    public static final DiagramPosition ORIGIN =
            new DiagramPosition(0.0, 0.0);

    public DiagramPosition {
        if (!Double.isFinite(x) || !Double.isFinite(y)) {
            throw new IllegalArgumentException(
                    "Diagram position must be finite."
            );
        }
    }

    public DiagramPosition moveBy(
            double deltaX,
            double deltaY
    ) {
        return new DiagramPosition(
                x + deltaX,
                y + deltaY
        );
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }

        if (!(obj instanceof DiagramPosition other)) {
            return false;
        }

        return Double.compare(x, other.x) == 0
                && Double.compare(y, other.y) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(x, y);
    }
}
