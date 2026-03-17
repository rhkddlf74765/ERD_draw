package com.example.ERD_generator.application.converter;

public interface PolicyInformedConverter <S, R, P>{
    R convert(S source, P policy);
}
