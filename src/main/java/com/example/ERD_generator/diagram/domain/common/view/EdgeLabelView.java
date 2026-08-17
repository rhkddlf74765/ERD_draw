package com.example.ERD_generator.diagram.domain.common.view;

import com.example.ERD_generator.diagram.domain.common.edge.EdgeLabels;

public record EdgeLabelView(
        String from,
        String middle,
        String to
) {

    public static EdgeLabelView from(
            EdgeLabels labels
    ) {
        return new EdgeLabelView(
                labels.source(),
                labels.middle(),
                labels.target()
        );
    }
}