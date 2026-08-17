package com.example.ERD_generator.sql.domain.rendering.identifier;

import java.util.List;
import java.util.stream.Collectors;

public interface SqlIdentifierRenderer {

    String render(
            String identifier
    );

    default String renderAll(
            List<String> identifiers
    ) {
        return identifiers.stream()
                .map(this::render)
                .collect(
                        Collectors.joining(", ")
                );
    }
}
