package com.example.ERD_generator.application.dto.ParsedDTO.parsedDTOBuilder;

import com.example.ERD_generator.application.dto.ParsedDTO.ParsedDTO;
import com.example.ERD_generator.application.dto.classifier.Action;

public abstract class ParsedDTOBuilder <T extends ParsedDTOBuilder<T>>{

    protected Action action;
    protected int lineNum;

    protected abstract T self();

    public T action(Action action) {
        this.action = action;
        return self();
    }

    public T lineNum(int lineNum) {
        this.lineNum = lineNum;
        return self();
    }

    public Action getAction() {
        return action;
    }
    public int getLineNum() {
        return lineNum;
    }

    // 최종적으로 ParsedDTO의 구현체를 반환
    public abstract ParsedDTO build();
}
