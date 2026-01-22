package Transformer;

import application.dto.transformSourceDTO.TransformSourceDTO;

public interface Transformer <T extends TransformSourceDTO, R>{
    public R transform(T source);
}
