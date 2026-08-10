package com.example.ERD_generator.diagram.domain.common.style;

public interface NodeStyle<SH extends NodeShape> {

    SH shape();

    String fillColor();

    String borderColor();

    double width();

    double height();
}
