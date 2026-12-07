package com.example.ERD_generator.relationalModel.transitional.state;

import java.util.Objects;

public record RelationalColumnTypeState(
        RelationalTypeFamily family,
        Integer length,
        Integer precision,
        Integer scale
) {

    public RelationalColumnTypeState {
        Objects.requireNonNull(
                family,
                "family must not be null."
        );
    }

    public static RelationalColumnTypeState of(
            RelationalTypeFamily family
    ) {
        return new RelationalColumnTypeState(
                family,
                null,
                null,
                null
        );
    }
}
