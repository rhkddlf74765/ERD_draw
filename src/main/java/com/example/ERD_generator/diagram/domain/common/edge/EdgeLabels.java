package com.example.ERD_generator.diagram.domain.common.edge;

public record EdgeLabels(
        String source,
        String middle,
        String target
) {
    public static final EdgeLabels EMPTY =
            new EdgeLabels("", "", "");

    public EdgeLabels {
        source = normalize(source);
        middle = normalize(middle);
        target = normalize(target);
    }

    private static String normalize(String value) {
        return value == null
                ? ""
                : value.trim();
    }

    public EdgeLabels withSource(
            String source
    ) {
        return new EdgeLabels(
                source,
                middle,
                target
        );
    }

    public EdgeLabels withmiddle(
            String middle
    ) {
        return new EdgeLabels(
                source,
                middle,
                target
        );
    }

    public EdgeLabels withTarget(
            String target
    ) {
        return new EdgeLabels(
                source,
                middle,
                target
        );
    }
}
