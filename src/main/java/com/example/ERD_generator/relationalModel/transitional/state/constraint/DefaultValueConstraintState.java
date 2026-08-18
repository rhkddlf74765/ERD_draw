package com.example.ERD_generator.relationalModel.transitional.state.constraint;

import com.example.ERD_generator.relationalModel.snapshot.constraint.ColumnConstraintSnapshot;
import com.example.ERD_generator.relationalModel.snapshot.constraint.DefaultValueConstraintSnapshot;

import java.math.BigDecimal;
import java.util.Objects;

public record DefaultValueConstraintState(
        DefaultValueTypeState type,
        String value
) implements ColumnConstraintState {

    public DefaultValueConstraintState {
        Objects.requireNonNull(
                type,
                "DEFAULT type은 null일 수 없습니다."
        );

        switch (type) {
            case STRING ->
                    Objects.requireNonNull(
                            value,
                            "STRING DEFAULT는 값을 가져야 합니다."
                    );

            case NUMBER ->
                    validateNumber(value);

            case BOOLEAN ->
                    validateBoolean(value);

            case NULL,
                 CURRENT_DATE,
                 CURRENT_TIMESTAMP -> {

                if (value != null) {
                    throw new IllegalArgumentException(
                            type + "은 별도의 value를 가지지 않습니다."
                    );
                }
            }
        }
    }

    @Override
    public ColumnConstraintSnapshot toSnapshot() {
        return DefaultValueConstraintSnapshot.from(this);
    }

    private static void validateNumber(String value) {
        Objects.requireNonNull(
                value,
                "NUMBER DEFAULT는 값을 가져야 합니다."
        );

        try {
            new BigDecimal(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "올바른 숫자가 아닙니다: " + value,
                    e
            );
        }
    }

    private static void validateBoolean(String value) {
        Objects.requireNonNull(
                value,
                "BOOLEAN DEFAULT는 값을 가져야 합니다."
        );

        if (!value.equalsIgnoreCase("true")
                && !value.equalsIgnoreCase("false")) {

            throw new IllegalArgumentException(
                    "BOOLEAN DEFAULT 값은 true 또는 false여야 합니다."
            );
        }
    }
}
