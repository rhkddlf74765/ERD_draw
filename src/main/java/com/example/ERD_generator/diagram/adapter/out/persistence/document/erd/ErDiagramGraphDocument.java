package com.example.ERD_generator.diagram.adapter.out.persistence.document.erd;

import java.util.List;
import java.util.Map;

public record ErDiagramGraphDocument(
    List<ErDiagramNodeDocument> nodes,
    List<ErDiagramEdgeDocument> edges,
    SchemaDiagramBindingDocument binding,
    Map<String, ErdNodeStyleDocument> customStyles
) {
    public ErDiagramGraphDocument {
        nodes = List.copyOf(nodes);
        edges = List.copyOf(edges);
        customStyles = Map.copyOf(customStyles);
    }
}
