package com.example.ERD_generator.controller.diagram.dto;

import com.example.ERD_generator.diagram.domain.common.DiagramPosition;

public record NodePositionUpdateRequest(
        double x,
        double y
) {

    public DiagramPosition toPosition() {
        return new DiagramPosition(
                x,
                y
        );
    }
}
