package com.example.ERD_generator.application.converter;

import com.example.ERD_generator.application.dto.requestDTO.classifier.Action;
import com.example.ERD_generator.application.dto.transformDTO.TransformDTO;

public interface DTOConverter <T, R extends TransformDTO>{
    /*
        T : Source Domain entity (ex. EntityType, Table, ...)
        R : Result DTO entity (ex. EntitySourceDTO, TableSourceDTO ...)
     */
    R convert(T source, Action action);
}
