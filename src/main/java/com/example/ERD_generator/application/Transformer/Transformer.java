package com.example.ERD_generator.application.Transformer;

public interface Transformer <S, T>{
    T transform(S source);
}
