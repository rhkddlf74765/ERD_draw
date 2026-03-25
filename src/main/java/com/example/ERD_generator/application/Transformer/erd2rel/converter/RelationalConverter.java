package com.example.ERD_generator.application.Transformer.erd2rel.converter;

public interface RelationalConverter <S, R>{

    R convert(S source);
    void fill(S source, R result);

}
