package com.example.ERD_generator.application.converter;

public interface BaseConverter<S,T>{
    T convert(S source);

}
