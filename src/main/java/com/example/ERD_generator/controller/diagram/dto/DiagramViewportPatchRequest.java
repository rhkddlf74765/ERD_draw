package com.example.ERD_generator.controller.diagram.dto;

import com.example.ERD_generator.diagram.domain.common.change.DiagramViewportChange;

public record DiagramViewportPatchRequest(
        Double x,
        Double y,
        Double width,
        Double height
) {

    public DiagramViewportChange toChange() {
        return new DiagramViewportChange(
                x,
                y,
                width,
                height
        );
    }
}
