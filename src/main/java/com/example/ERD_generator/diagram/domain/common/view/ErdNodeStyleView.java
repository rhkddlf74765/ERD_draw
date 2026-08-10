package com.example.ERD_generator.diagram.domain.common.view;

import com.example.ERD_generator.diagram.domain.erd.style.ErdNodeStyle;

public record ErdNodeStyleView(
        String shape,
        String fillColor,
        String borderColor,
        double width,
        double height
) {

    public static ErdNodeStyleView from(
            ErdNodeStyle style
    ) {
        return new ErdNodeStyleView(
                style.shape().name(),
                style.fillColor(),
                style.borderColor(),
                style.width(),
                style.height()
        );
    }
}