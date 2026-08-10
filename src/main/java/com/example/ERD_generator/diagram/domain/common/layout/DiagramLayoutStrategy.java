package com.example.ERD_generator.diagram.domain.common.layout;

public interface DiagramLayoutStrategy {

    DiagramLayoutResult calculate(
            DiagramLayoutInput input
    );

}
