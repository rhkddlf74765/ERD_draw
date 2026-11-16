package com.example.ERD_generator.diagram.domain.erd.layout;

import com.example.ERD_generator.diagram.domain.common.DiagramPosition;
import com.example.ERD_generator.diagram.domain.erd.ErDiagramNode;
import com.example.ERD_generator.diagram.domain.erd.style.ErdNodeStyle;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Component;

@Component
public class ErdNodeSpawnPositionPolicy {

    private static final double START_X = 80.0;
    private static final double START_Y = 80.0;
    private static final double COLUMN_GAP = 220.0;
    private static final double ROW_GAP = 140.0;
    private static final int COLUMNS = 4;

    private static final double LOCAL_GAP = 48.0;
    private static final int LOCAL_RADIUS_STEPS = 4;
    private static final int MAX_GLOBAL_SLOTS = 10_000;

    public DiagramPosition nextEntityPosition(
            List<ErDiagramNode> existingNodes,
            ErdNodeStyle newNodeStyle
    ) {
        return firstAvailableGlobalPosition(
                existingNodes,
                newNodeStyle
        );
    }

    public DiagramPosition nextAttributePosition(
            ErDiagramNode ownerNode,
            List<ErDiagramNode> existingNodes,
            ErdNodeStyle newNodeStyle
    ) {
        Objects.requireNonNull(ownerNode);
        Objects.requireNonNull(existingNodes);
        Objects.requireNonNull(newNodeStyle);

        NodeBounds ownerBounds =
                NodeBounds.of(
                        ownerNode
                );

        for (int radius = 1; radius <= LOCAL_RADIUS_STEPS; radius++) {
            for (DiagramPosition candidate : attributeCandidates(ownerBounds, newNodeStyle, radius)) {
                if (isAvailable(candidate, newNodeStyle, existingNodes)) {
                    return candidate;
                }
            }
        }

        return firstAvailableGlobalPosition(
                existingNodes,
                newNodeStyle
        );
    }

    public DiagramPosition nextRelationshipPosition(
            List<ErDiagramNode> participantNodes,
            List<ErDiagramNode> existingNodes,
            ErdNodeStyle newNodeStyle
    ) {
        Objects.requireNonNull(participantNodes);
        Objects.requireNonNull(existingNodes);
        Objects.requireNonNull(newNodeStyle);

        if (participantNodes.isEmpty()) {
            return firstAvailableGlobalPosition(
                    existingNodes,
                    newNodeStyle
            );
        }

        DiagramPosition center =
                centerOf(
                        participantNodes,
                        newNodeStyle
                );

        if (isAvailable(center, newNodeStyle, existingNodes)) {
            return center;
        }

        for (int radius = 1; radius <= LOCAL_RADIUS_STEPS; radius++) {
            for (DiagramPosition candidate : radialCandidates(center, radius)) {
                if (isAvailable(candidate, newNodeStyle, existingNodes)) {
                    return candidate;
                }
            }
        }

        return firstAvailableGlobalPosition(
                existingNodes,
                newNodeStyle
        );
    }

    private List<DiagramPosition> attributeCandidates(
            NodeBounds ownerBounds,
            ErdNodeStyle newNodeStyle,
            int radius
    ) {
        double gap =
                LOCAL_GAP * radius;

        double centerX =
                ownerBounds.centerX();

        double centerY =
                ownerBounds.centerY();

        double rightX =
                ownerBounds.right + gap;

        double leftX =
                ownerBounds.left - newNodeStyle.width() - gap;

        double belowY =
                ownerBounds.bottom + gap;

        double aboveY =
                ownerBounds.top - newNodeStyle.height() - gap;

        double centeredX =
                centerX - newNodeStyle.width() / 2.0;

        double centeredY =
                centerY - newNodeStyle.height() / 2.0;

        return List.of(
                new DiagramPosition(rightX, centeredY),
                new DiagramPosition(centeredX, belowY),
                new DiagramPosition(leftX, centeredY),
                new DiagramPosition(centeredX, aboveY),
                new DiagramPosition(rightX, belowY),
                new DiagramPosition(leftX, belowY),
                new DiagramPosition(rightX, aboveY),
                new DiagramPosition(leftX, aboveY)
        );
    }

    private DiagramPosition centerOf(
            List<ErDiagramNode> nodes,
            ErdNodeStyle newNodeStyle
    ) {
        double xSum = 0.0;
        double ySum = 0.0;

        for (ErDiagramNode node : nodes) {
            NodeBounds bounds =
                    NodeBounds.of(
                            node
                    );

            xSum += bounds.centerX();
            ySum += bounds.centerY();
        }

        return new DiagramPosition(
                xSum / nodes.size() - newNodeStyle.width() / 2.0,
                ySum / nodes.size() - newNodeStyle.height() / 2.0
        );
    }

    private List<DiagramPosition> radialCandidates(
            DiagramPosition center,
            int radius
    ) {
        double offset =
                LOCAL_GAP * radius;

        return List.of(
                new DiagramPosition(center.x() + offset, center.y()),
                new DiagramPosition(center.x() - offset, center.y()),
                new DiagramPosition(center.x(), center.y() + offset),
                new DiagramPosition(center.x(), center.y() - offset),
                new DiagramPosition(center.x() + offset, center.y() + offset),
                new DiagramPosition(center.x() - offset, center.y() + offset),
                new DiagramPosition(center.x() + offset, center.y() - offset),
                new DiagramPosition(center.x() - offset, center.y() - offset)
        );
    }

    private DiagramPosition firstAvailableGlobalPosition(
            List<ErDiagramNode> existingNodes,
            ErdNodeStyle newNodeStyle
    ) {
        Objects.requireNonNull(existingNodes);
        Objects.requireNonNull(newNodeStyle);

        for (int index = 0; index < MAX_GLOBAL_SLOTS; index++) {
            DiagramPosition candidate =
                    positionOfGlobalSlot(
                            index
                    );

            if (isAvailable(candidate, newNodeStyle, existingNodes)) {
                return candidate;
            }
        }

        throw new IllegalStateException(
                "Cannot find available ERD node position."
        );
    }

    private DiagramPosition positionOfGlobalSlot(
            int index
    ) {
        int row = index / COLUMNS;
        int column = index % COLUMNS;

        return new DiagramPosition(
                START_X + column * COLUMN_GAP,
                START_Y + row * ROW_GAP
        );
    }

    private boolean isAvailable(
            DiagramPosition candidate,
            ErdNodeStyle newNodeStyle,
            List<ErDiagramNode> existingNodes
    ) {
        if (candidate.x() < 0.0 || candidate.y() < 0.0) {
            return false;
        }

        NodeBounds candidateBounds =
                NodeBounds.of(
                        candidate,
                        newNodeStyle
                );

        return existingNodes.stream()
                .map(NodeBounds::of)
                .noneMatch(candidateBounds::overlaps);
    }

    private record NodeBounds(
            double left,
            double top,
            double right,
            double bottom
    ) {

        private static final double MARGIN = 24.0;

        static NodeBounds of(
                ErDiagramNode node
        ) {
            return of(
                    node.getPosition(),
                    node.getStyle()
            );
        }

        static NodeBounds of(
                DiagramPosition position,
                ErdNodeStyle style
        ) {
            return new NodeBounds(
                    position.x() - MARGIN,
                    position.y() - MARGIN,
                    position.x() + style.width() + MARGIN,
                    position.y() + style.height() + MARGIN
            );
        }

        double centerX() {
            return (left + right) / 2.0;
        }

        double centerY() {
            return (top + bottom) / 2.0;
        }

        boolean overlaps(
                NodeBounds other
        ) {
            return left < other.right
                    && right > other.left
                    && top < other.bottom
                    && bottom > other.top;
        }
    }
}
