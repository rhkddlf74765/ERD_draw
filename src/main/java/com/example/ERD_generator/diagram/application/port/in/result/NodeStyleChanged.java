package com.example.ERD_generator.diagram.application.port.in.result;

import com.example.ERD_generator.diagram.domain.common.view.ErdNodeStyleView;
import com.example.ERD_generator.diagram.domain.erd.change.ErdNodeStyleChange;

public record NodeStyleChanged(
        String nodeId,
        ErdNodeStyleView style
) {

    public static NodeStyleChanged from(
            ErdNodeStyleChange change
    ) {
        return new NodeStyleChanged(
                change.nodeId().value(),
                ErdNodeStyleView.from(
                        change.style()
                )
        );
    }
}