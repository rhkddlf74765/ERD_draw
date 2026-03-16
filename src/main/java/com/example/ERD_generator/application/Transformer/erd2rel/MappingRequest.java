package com.example.ERD_generator.application.Transformer.erd2rel;

public record MappingRequest<S>(
    S source,
    Long userId
) {
}
