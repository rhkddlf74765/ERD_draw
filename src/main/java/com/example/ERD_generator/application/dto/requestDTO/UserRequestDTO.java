package com.example.ERD_generator.application.dto.requestDTO;

import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedDTO;
import com.example.ERD_generator.application.dto.requestDTO.classifier.Action;
import com.example.ERD_generator.application.dto.requestDTO.classifier.DisplayMode;
import com.example.ERD_generator.application.dto.requestDTO.classifier.ExecutionPolicy;

public class UserRequestDTO {
    private DisplayMode displayMode;
    private ExecutionPolicy executionPolicy;
    private ParsedDTO parsedDTO;
    private Action action;
    private int lineNumber;

    public UserRequestDTO(ParsedDTO parsedDTO , DisplayMode displayMode , ExecutionPolicy executionPolicy, Action action, int lineNumber) {
        this.parsedDTO = parsedDTO;
        this.displayMode = displayMode;
        this.executionPolicy = executionPolicy;
        this.action = action;
        this.lineNumber = lineNumber;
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

    public Action getAction() {
        return action;
    }

    public void setAction(Action action) {
        this.action = action;
    }

    public int getLineNumber() {
        return lineNumber;
    }

    public void setLineNumber(int lineNumber) {
        this.lineNumber = lineNumber;
    }
}
