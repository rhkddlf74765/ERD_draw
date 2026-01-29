package com.example.ERD_generator.application.dto.requestDTO.ParsedDTO;

public abstract class ParsedDTOBuilder<T extends ParsedDTOBuilder<T>>{
    protected int lineNum;

    protected abstract T self();

    public T lineNum(int lineNum){
        this.lineNum = lineNum;
        return self();
    }

    public abstract ParsedDTO build();
}
