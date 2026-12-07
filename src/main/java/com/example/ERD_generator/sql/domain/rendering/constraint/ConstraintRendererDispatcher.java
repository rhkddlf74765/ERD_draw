package com.example.ERD_generator.sql.domain.rendering.constraint;

import com.example.ERD_generator.sql.domain.preparation.constraint.TableConstraint;
import com.example.ERD_generator.sql.domain.rendering.DialectRenderingProfile;

import java.util.*;

public final class ConstraintRendererDispatcher {

    private final Map<
            Class<? extends TableConstraint>,
            ConstraintRenderer<? extends TableConstraint>
            > renderers;

    public ConstraintRendererDispatcher(
            List<ConstraintRenderer<? extends TableConstraint>> renderers
    ) {
        Objects.requireNonNull(renderers);

        Map<
            Class<? extends TableConstraint>,
            ConstraintRenderer<? extends TableConstraint>
            >
            registry = new HashMap<>();

        for (ConstraintRenderer<? extends TableConstraint> renderer : renderers) {

            ConstraintRenderer<? extends TableConstraint> previous =
                    registry.put(
                            renderer.constraintType(),
                            renderer
                    );

            if (previous != null) {
                throw new IllegalArgumentException(
                        "Renderer registered twice for the same constraint type: "
                                + renderer.constraintType().getSimpleName()
                );
            }
        }

        this.renderers =
                Map.copyOf(registry);
    }

    public List<String> renderAll(
            String tableName,
            List<TableConstraint> constraints,
            DialectRenderingProfile context
    ) {
        List<String> result =
                new ArrayList<>();

        Map<
                Class<? extends TableConstraint>,
                Integer
                > occurrences =
                new HashMap<>();

        for (TableConstraint constraint : constraints) {

            Class<? extends TableConstraint> type =
                    constraint
                            .getClass()
                            .asSubclass(
                                    TableConstraint.class
                            );

            int occurrence =
                    occurrences.merge(
                            type,
                            1,
                            Integer::sum
                    );

            result.add(
                    render(
                            tableName,
                            constraint,
                            occurrence,
                            context
                    )
            );
        }

        return List.copyOf(result);
    }

    private String render(
            String tableName,
            TableConstraint constraint,
            int occurrence,
            DialectRenderingProfile context
    ) {
        ConstraintRenderer<? extends TableConstraint> renderer =
                renderers.get(
                        constraint.getClass()
                );

        if (renderer == null) {
            throw new IllegalStateException(
                    "No ConstraintRenderer registered for: "
                            + constraint
                            .getClass()
                            .getSimpleName()
            );
        }

        return renderTyped(
                renderer,
                tableName,
                constraint,
                occurrence,
                context
        );
    }

    @SuppressWarnings("unchecked")
    private <C extends TableConstraint> String renderTyped(
            ConstraintRenderer<? extends TableConstraint> renderer,
            String tableName,
            TableConstraint constraint,
            int occurrence,
            DialectRenderingProfile context
    ) {
        ConstraintRenderer<C> typedRenderer =
                (ConstraintRenderer<C>) renderer;

        return typedRenderer.render(
                tableName,
                (C) constraint,
                occurrence,
                context
        );
    }
}
