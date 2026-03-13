package com.example.ERD_generator.application.Transformer.erd2rel;

public record KeySpecConstraint(
        boolean needNotNull,
        boolean needUnique
) {
}
