package com.example.ERD_generator.diagram.adapter.out.persistence.document.erd;

import java.util.Map;

public record SchemaDiagramBindingDocument(
        Map<Long, String> bindings
) {
    public SchemaDiagramBindingDocument {
        bindings = Map.copyOf(bindings);
    }
}
