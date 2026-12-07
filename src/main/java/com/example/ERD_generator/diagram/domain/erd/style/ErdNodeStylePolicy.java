package com.example.ERD_generator.diagram.domain.erd.style;

import com.example.ERD_generator.diagram.domain.common.style.NodeStylePolicy;
import com.example.ERD_generator.diagram.domain.erd.ErdNodeType;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

public final class ErdNodeStylePolicy
        implements NodeStylePolicy<
                ErdNodeType,
        ErdNodeStyle,
        ErdNodeShape
        > {

    @Override
    public Set<ErdNodeType> supportedTypes() {
        return EnumSet.allOf(ErdNodeType.class);
    }

    public Set<ErdNodeShape> allowedShapesOf(
            ErdNodeType type
    ) {
        return ErdNodeShape.allowedOf(type);
    }

    @Override
    public ErdNodeStyle defaultStyleOf(
            ErdNodeType type
    ) {
        return ErdNodeStyle.defaultOf(type);
    }

    @Override
    public void validate(
            ErdNodeType type,
            ErdNodeStyle style
    ) {
        Objects.requireNonNull(type);
        Objects.requireNonNull(style);

        if (!supports(type)) {
            throw new IllegalArgumentException(
                    "Unsupported ERD node type: " + type
            );
        }

        if (!allowedShapesOf(type).contains(style.shape())) {
            throw new IllegalArgumentException(
                    type + " cannot use shape: "
                            + style.shape()
            );
        }
    }
}
