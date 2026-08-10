package com.example.ERD_generator.diagram.domain.relational.style;

import com.example.ERD_generator.diagram.domain.common.style.NodeShape;
import com.example.ERD_generator.diagram.domain.relational.RelationalNodeType;

import java.util.Set;

public enum RelationalNodeShape implements NodeShape {
    TABLE;

    public static RelationalNodeShape defaultOf(RelationalNodeType type) {
        return switch (type) {
            case TABLE -> TABLE;
        };
    }

    public static Set<RelationalNodeShape> allowedShapesOf(RelationalNodeType type) {
        return switch (type) {
            case TABLE -> Set.of(TABLE);
        };
    }
}
