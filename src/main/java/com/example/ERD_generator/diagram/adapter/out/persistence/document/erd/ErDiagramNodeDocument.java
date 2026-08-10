package com.example.ERD_generator.diagram.adapter.out.persistence.document.erd;

public record ErDiagramNodeDocument(
        String id,
        String nodeType,
        String label,
        PositionDocument position,
        ErdNodeStyleDocument style
) {
}
