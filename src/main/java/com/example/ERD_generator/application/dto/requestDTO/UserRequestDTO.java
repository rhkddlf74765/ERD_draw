package com.example.ERD_generator.application.dto.requestDTO;

import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedDTO;
import com.example.ERD_generator.application.dto.requestDTO.classifier.Action;
import com.example.ERD_generator.application.dto.requestDTO.classifier.DisplayMode;
import com.example.ERD_generator.application.dto.requestDTO.classifier.ExecutionPolicy;

public class UserRequestDTO {
    private DisplayMode displayMode;
    private ExecutionPolicy executionPolicy;
    private String content;

    public UserRequestDTO(){}

    public UserRequestDTO(DisplayMode displayMode , ExecutionPolicy executionPolicy, String content) {
        this.displayMode = displayMode;
        this.executionPolicy = executionPolicy;
        this.content = content;
    }

    public DisplayMode getDisplayMode() {
        return displayMode;
    }

    public void setDisplayMode(DisplayMode displayMode) {
        this.displayMode = displayMode;
    }

    public ExecutionPolicy getExecutionPolicy() {
        return executionPolicy;
    }

    public void setExecutionPolicy(ExecutionPolicy executionPolicy) {
        this.executionPolicy = executionPolicy;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }
}
