package com.example.ERD_generator.application.dto.ParsedDTO;

import com.example.ERD_generator.application.dto.classifier.Action;

public abstract class ParsedDTOBuilder<T extends ParsedDTOBuilder<T>>{
    protected Action action;
    protected int lineNum;

    protected abstract T self();

    public T action(Action action){
        this.action = action;
        return self();
    }

    public T lineNum(int lineNum){
        this.lineNum = lineNum;
        return self();
    }

    public abstract ParsedDTO build();
}
