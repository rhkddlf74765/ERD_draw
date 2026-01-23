package application.converter;

import application.dto.classifier.Action;
import application.dto.transformDTO.TransformDTO;

public interface DTOConverter <T, R extends TransformDTO>{
    /*
        T : Source Domain entity (ex. EntityType, Table, ...)
        R : Result DTO entity (ex. EntitySourceDTO, TableSourceDTO ...)
     */
    R convert(T source, Action action);
}
