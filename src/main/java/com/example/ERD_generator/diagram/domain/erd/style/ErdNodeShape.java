package com.example.ERD_generator.diagram.domain.erd.style;

import com.example.ERD_generator.diagram.domain.common.style.NodeShape;
import com.example.ERD_generator.diagram.domain.erd.ErdNodeType;

import java.util.Set;

public enum ErdNodeShape implements NodeShape {

    CIRCLE,
    ELLIPSE,
    RECTANGLE,
    ROUNDED_RECTANGLE,
    DIAMOND;


    public static ErdNodeShape defaultOf(ErdNodeType type) {
        return switch (type) {
            case ENTITY -> RECTANGLE;
            case ATTRIBUTE -> ELLIPSE;
            case RELATIONSHIP -> DIAMOND;
        };
    }

    public static Set<ErdNodeShape> allowedOf(
            ErdNodeType type
    ) {
        return switch (type) {
            case ENTITY -> Set.of(
                    CIRCLE,
                    RECTANGLE,
                    ROUNDED_RECTANGLE
            );

            case ATTRIBUTE -> Set.of(
                    CIRCLE,
                    ELLIPSE
            );

            case RELATIONSHIP -> Set.of(
                    CIRCLE,
                    DIAMOND
            );
        };
    }

    public static boolean isAllowed(
            ErdNodeType type,
            ErdNodeShape shape
    ) {
        return allowedOf(type).contains(shape);
    }
}
