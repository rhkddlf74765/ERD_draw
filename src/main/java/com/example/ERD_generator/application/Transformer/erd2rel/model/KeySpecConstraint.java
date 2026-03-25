package com.example.ERD_generator.application.Transformer.erd2rel.model;

public record KeySpecConstraint(
        boolean needNotNull,
        boolean needUnique
) {
}
