package com.example.ERD_generator.application.converter;

public interface PolicyInformedConverter <S, R, P>{
    R convert(S source, P policy);

    /**
     * 이미 있는 결과 객체에 변환 내용을 채운다. 기본으로는 지원하지 않으며, 필요한 변환기만 재정의한다.
     *
     * @param source 변환할 원본
     * @param policy 변환 정책
     * @param result 내용을 채울 결과 객체
     * @throws UnsupportedOperationException 재정의하지 않은 변환기에서 호출한 경우
     */
    default void fill(S source, P policy, R result) {
        throw new UnsupportedOperationException("This converter does not support fill");
    }
}
