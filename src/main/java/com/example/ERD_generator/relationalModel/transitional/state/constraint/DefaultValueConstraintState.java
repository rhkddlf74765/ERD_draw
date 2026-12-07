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
                "DEFAULT type must not be null."
        );

        switch (type) {
            case STRING ->
                    Objects.requireNonNull(
                            value,
                            "STRING DEFAULT needs a value."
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
                            type + " takes no separate value."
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
                "NUMBER DEFAULT needs a value."
        );

        try {
            new BigDecimal(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Not a valid number: " + value,
                    e
            );
        }
    }

    private static void validateBoolean(String value) {
        Objects.requireNonNull(
                value,
                "BOOLEAN DEFAULT needs a value."
        );

        if (!value.equalsIgnoreCase("true")
                && !value.equalsIgnoreCase("false")) {

            throw new IllegalArgumentException(
                    "BOOLEAN DEFAULT must be true or false."
            );
        }
    }
}
