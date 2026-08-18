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
                "family는 null일 수 없습니다."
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
