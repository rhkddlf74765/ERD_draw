package com.example.ERD_generator.application.converter;

import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;

public interface SchemaElementConverter <S extends SchemaElement, T>{
    T convert(S source);
}
