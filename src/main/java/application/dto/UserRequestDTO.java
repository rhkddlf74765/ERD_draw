package application.dto;

import application.dto.ParsedDTO.CommandDTO;
import application.dto.classifier.DisplayMode;
import application.dto.classifier.ExecutionPolicy;

public class UserRequestDTO {
    private DisplayMode displayMode;
    private ExecutionPolicy executionPolicy;
    private CommandDTO command;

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

    public CommandDTO getCommand() {
        return command;
    }

    public void setCommand(CommandDTO command) {
        this.command = command;
    }
}
