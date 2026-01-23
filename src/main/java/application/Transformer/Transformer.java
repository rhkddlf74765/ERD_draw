package application.Transformer;

import application.dto.transformDTO.TransformDTO;

public interface Transformer <T extends TransformDTO, R>{
    public R transform(T source);
}
