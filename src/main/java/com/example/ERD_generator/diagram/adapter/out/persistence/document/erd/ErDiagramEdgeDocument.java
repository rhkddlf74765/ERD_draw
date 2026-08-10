package com.example.ERD_generator.diagram.adapter.out.persistence.document.erd;

public record ErDiagramEdgeDocument(
        String id,
        String sourceNodeId,
        String targetNodeId,
        String direction,
        EdgeLabelsDocument labels,
        ErdEdgeStyleDocument style
) {
}
