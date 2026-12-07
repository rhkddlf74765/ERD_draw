package com.example.ERD_generator.sql.domain.dialect.postgres.rendering.constraint;

import com.example.ERD_generator.sql.domain.preparation.DeferrableOption;
import com.example.ERD_generator.sql.domain.preparation.ForeignKeyMatchType;
import com.example.ERD_generator.sql.domain.preparation.ReferentialAction;
import com.example.ERD_generator.sql.domain.rendering.constraint.ForeignKeyRenderingPolicy;

public final class PostgreSqlForeignKeyRenderingPolicy
        implements ForeignKeyRenderingPolicy {

    @Override
    public String renderMatch(
            ForeignKeyMatchType type
    ) {
        return switch (type) {

            case UNSPECIFIED ->
                    "";

            case SIMPLE ->
                    " MATCH SIMPLE";

            case FULL ->
                    " MATCH FULL";
        };
    }

    @Override
    public String renderOnDelete(
            ReferentialAction action
    ) {
        if (action
                == ReferentialAction.UNSPECIFIED) {

            return "";
        }

        return " ON DELETE "
                + renderAction(action);
    }

    @Override
    public String renderOnUpdate(
            ReferentialAction action
    ) {
        if (action
                == ReferentialAction.UNSPECIFIED) {

            return "";
        }

        return " ON UPDATE "
                + renderAction(action);
    }

    @Override
    public String renderDeferrable(
            DeferrableOption option
    ) {
        return switch (option) {

            case UNSPECIFIED ->
                    "";

            case NOT_DEFERRABLE ->
                    " NOT DEFERRABLE";

            case INITIALLY_IMMEDIATE ->
                    " DEFERRABLE INITIALLY IMMEDIATE";

            case INITIALLY_DEFERRED ->
                    " DEFERRABLE INITIALLY DEFERRED";
        };
    }

    private String renderAction(
            ReferentialAction action
    ) {
        return switch (action) {

            case NO_ACTION ->
                    "NO ACTION";

            case RESTRICT ->
                    "RESTRICT";

            case CASCADE ->
                    "CASCADE";

            case SET_NULL ->
                    "SET NULL";

            case SET_DEFAULT ->
                    "SET DEFAULT";

            case UNSPECIFIED ->
                    throw new IllegalStateException(
                            "UNSPECIFIED is not rendered to SQL."
                    );
        };
    }
}
