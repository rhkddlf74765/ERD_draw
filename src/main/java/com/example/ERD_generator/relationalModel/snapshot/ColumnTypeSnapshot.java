package com.example.ERD_generator.relationalModel.snapshot;

import com.example.ERD_generator.relationalModel.transitional.state.RelationalColumnTypeState;

import java.util.Objects;

public record ColumnTypeSnapshot(
        RelationalTypeFamily family,
        Integer length,
        Integer precision,
        Integer scale
) {

    public ColumnTypeSnapshot {
        Objects.requireNonNull(
                family,
                "family must not be null."
        );
    }

    public static ColumnTypeSnapshot from(
            RelationalColumnTypeState state
    ) {
        return new ColumnTypeSnapshot(
                toSnapshotFamily(
                        state.family()
                ),
                state.length(),
                state.precision(),
                state.scale()
        );
    }

    private static RelationalTypeFamily toSnapshotFamily(
            com.example.ERD_generator.relationalModel.transitional.state.RelationalTypeFamily family
    ) {
        return switch (family) {
            case INTEGER ->
                    RelationalTypeFamily.INTEGER;

            case VARCHAR ->
                    RelationalTypeFamily.VARCHAR;

            case BIGINT ->
                    RelationalTypeFamily.BIGINT;

            case FLOAT ->
                    RelationalTypeFamily.FLOAT;

            case DOUBLE ->
                    RelationalTypeFamily.DOUBLE;

            case DATE ->
                    RelationalTypeFamily.DATE;

            case TIME ->
                    RelationalTypeFamily.TIME;

            case DATETIME ->
                    RelationalTypeFamily.DATETIME;

            case TIMEZONE ->
                    RelationalTypeFamily.TIMEZONE;

            case TIMESTAMP ->
                    RelationalTypeFamily.TIMESTAMP;

            case BOOLEAN ->
                    RelationalTypeFamily.BOOLEAN;
        };
    }
}
