package com.example.ERD_generator.diagram.domain.relational.style;

import com.example.ERD_generator.diagram.domain.common.style.NodeStylePolicy;
import com.example.ERD_generator.diagram.domain.relational.RelationalNodeType;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

public final class RelationalNodeStylePolicy implements NodeStylePolicy<
        RelationalNodeType,
        RelationalTableStyle,
        RelationalNodeShape
        > {

    @Override
    public Set<RelationalNodeType> supportedTypes() {
        return EnumSet.allOf(RelationalNodeType.class);
    }

    @Override
    public Set<RelationalNodeShape> allowedShapesOf(RelationalNodeType type) {
        return RelationalNodeShape.allowedShapesOf(type);
    }

    @Override
    public RelationalTableStyle defaultStyleOf(
            RelationalNodeType type
    ) {
        return RelationalTableStyle.defaultOf(type);
    }

    @Override
    public void validate(
            RelationalNodeType type,
            RelationalTableStyle style
    ) {
        Objects.requireNonNull(type);
        Objects.requireNonNull(style);

        if (!supports(type)) {
            throw new IllegalArgumentException(
                    "Unsupported relational node type: "
                            + type
            );
        }
    }

    private IllegalArgumentException unsupportedType(
            RelationalNodeType type
    ) {
        return new IllegalArgumentException(
                "Type not supported in the relational diagram: "
                        + type
        );
    }


}
