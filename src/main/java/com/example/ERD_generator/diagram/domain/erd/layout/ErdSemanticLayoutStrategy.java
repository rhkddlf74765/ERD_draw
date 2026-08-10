package com.example.ERD_generator.diagram.domain.erd.layout;

import com.example.ERD_generator.diagram.domain.common.layout.DiagramLayoutInput;
import com.example.ERD_generator.diagram.domain.common.layout.DiagramLayoutResult;
import com.example.ERD_generator.diagram.domain.common.layout.DiagramLayoutStrategy;

public class ErdSemanticLayoutStrategy implements DiagramLayoutStrategy {

    @Override
    public DiagramLayoutResult calculate(
            DiagramLayoutInput input
    ) {

        /*
         * input.nodes()의 type을 확인하여
         *
         * ENTITY
         * ATTRIBUTE
         * RELATIONSHIP
         *
         * 의미에 맞춰 위치 계산.
         */

        // 실제 구현은 추후
        throw new UnsupportedOperationException(
                "Not implemented yet."
        );
    }

}
