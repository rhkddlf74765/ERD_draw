package com.example.ERD_generator.application.converter;

public interface PolicyInformedConverter <S, R, P>{
    R convert(S source, P policy);

    default void fill(S source, P policy, R result) {
        throw new UnsupportedOperationException("이 컨버터는 fill 메서드를 지원하지 않음");
    }
}
