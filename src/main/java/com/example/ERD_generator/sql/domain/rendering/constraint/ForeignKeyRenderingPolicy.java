package com.example.ERD_generator.sql.domain.rendering.constraint;

import com.example.ERD_generator.sql.domain.preparation.DeferrableOption;
import com.example.ERD_generator.sql.domain.preparation.ForeignKeyMatchType;
import com.example.ERD_generator.sql.domain.preparation.ReferentialAction;

public interface ForeignKeyRenderingPolicy {

    String renderMatch(
            ForeignKeyMatchType type
    );

    String renderOnDelete(
            ReferentialAction action
    );

    String renderOnUpdate(
            ReferentialAction action
    );

    String renderDeferrable(
            DeferrableOption option
    );
}
