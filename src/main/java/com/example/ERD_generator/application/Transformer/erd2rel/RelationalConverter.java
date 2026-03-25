package com.example.ERD_generator.application.Transformer.erd2rel;

public interface RelationalConverter <S, R>{

    R convert(S source);
    void fill(S source, R result);

}
