package com.example.ERD_generator.application.Transformer;

import com.example.ERD_generator.application.dto.transformDTO.TransformDTO;

public interface Transformer <T>{
    public void transform(T source);
}
