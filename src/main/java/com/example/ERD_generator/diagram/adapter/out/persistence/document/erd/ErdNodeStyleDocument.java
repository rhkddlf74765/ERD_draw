package com.example.ERD_generator.diagram.adapter.out.persistence.document.erd;

public record ErdNodeStyleDocument(
        String shape,
        String fillColor,
        String borderColor,
        double width,
        double height
) {
}
