package com.example.ERD_generator.diagram.domain.common.layout.strategy;

import com.example.ERD_generator.diagram.domain.common.DiagramPosition;
import com.example.ERD_generator.diagram.domain.common.layout.DiagramLayoutInput;
import com.example.ERD_generator.diagram.domain.common.layout.DiagramLayoutResult;
import com.example.ERD_generator.diagram.domain.common.layout.DiagramLayoutStrategy;
import com.example.ERD_generator.diagram.domain.common.layout.LayoutNode;
import com.example.ERD_generator.diagram.domain.common.node.DiagramNodeId;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class GridLayoutStrategy implements DiagramLayoutStrategy {

    private static final int DEFAULT_COLUMNS = 4;

    private static final double START_X = 80.0;
    private static final double START_Y = 80.0;

    private static final double HORIZONTAL_GAP = 80.0;
    private static final double VERTICAL_GAP = 80.0;

    private final int columns;

    public GridLayoutStrategy() {
        this(DEFAULT_COLUMNS);
    }

    public GridLayoutStrategy(
            int columns
    ) {
        if (columns <= 0) {
            throw new IllegalArgumentException(
                    "Columns must be greater than 0."
            );
        }

        this.columns = columns;
    }

    @Override
    public DiagramLayoutResult calculate(
            DiagramLayoutInput input
    ) {
        List<LayoutNode> nodes =
                input.nodes();

        if (nodes.isEmpty()) {
            return DiagramLayoutResult.empty();
        }

        Map<DiagramNodeId, DiagramPosition> result =
                new LinkedHashMap<>();

        /*
         * 각 열/행에서 가장 큰 Node 크기를 기준으로 배치한다.
         * 따라서 Node 크기가 서로 다르더라도 단순 겹침을 줄일 수 있다.
         */
        double maxWidth =
                nodes.stream()
                        .mapToDouble(LayoutNode::width)
                        .max()
                        .orElse(0.0);

        double maxHeight =
                nodes.stream()
                        .mapToDouble(LayoutNode::height)
                        .max()
                        .orElse(0.0);

        for (int i = 0; i < nodes.size(); i++) {

            LayoutNode node =
                    nodes.get(i);

            int row = i / columns;
            int column = i % columns;

            double x =
                    START_X
                            + column
                            * (maxWidth + HORIZONTAL_GAP);

            double y =
                    START_Y
                            + row
                            * (maxHeight + VERTICAL_GAP);

            result.put(
                    node.id(),
                    new DiagramPosition(x, y)
            );
        }

        return new DiagramLayoutResult(result);
    }
}
