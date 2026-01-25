package com.example.ERD_generator.application.dto;

import com.example.ERD_generator.application.dto.ParsedDTO.ParsedDTO;
import com.example.ERD_generator.application.dto.classifier.DisplayMode;
import com.example.ERD_generator.application.dto.classifier.ExecutionPolicy;

public class UserRequestDTO {
    private DisplayMode displayMode;
    private ExecutionPolicy executionPolicy;
    private ParsedDTO parsedDTO;

    public UserRequestDTO(ParsedDTO parsedDTO , DisplayMode displayMode , ExecutionPolicy executionPolicy) {
        this.parsedDTO = parsedDTO;
        this.displayMode = displayMode;
        this.executionPolicy = executionPolicy;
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

    public ParsedDTO getParsedDTO() {
        return parsedDTO;
    }

    public void setParsedDTO(ParsedDTO parsedDTO) {
        this.parsedDTO = parsedDTO;
    }
}
