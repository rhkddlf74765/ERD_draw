package com.example.ERD_generator.relationalModel.snapshot.constraint;

import com.example.ERD_generator.relationalModel.transitional.state.constraint.DefaultValueConstraintState;

public record DefaultValueConstraintSnapshot(
        DefaultValueTypeSnapshot type,
        String value
) implements ColumnConstraintSnapshot {

    public static DefaultValueConstraintSnapshot from(
            DefaultValueConstraintState state
    ) {
        DefaultValueTypeSnapshot type =
                switch (state.type()) {
                    case STRING ->
                            DefaultValueTypeSnapshot.STRING;

                    case NUMBER ->
                            DefaultValueTypeSnapshot.NUMBER;

                    case BOOLEAN ->
                            DefaultValueTypeSnapshot.BOOLEAN;

                    case NULL ->
                            DefaultValueTypeSnapshot.NULL;

                    case CURRENT_DATE ->
                            DefaultValueTypeSnapshot.CURRENT_DATE;

                    case CURRENT_TIMESTAMP ->
                            DefaultValueTypeSnapshot.CURRENT_TIMESTAMP;
                };

        return new DefaultValueConstraintSnapshot(
                type,
                state.value()
        );
    }
}
