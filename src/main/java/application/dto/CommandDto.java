package application.dto;

import application.dto.classifier.Action;
import application.dto.classifier.Type;

public class CommandDto {
    private Type type;
    private Action action;
    String value;

    public CommandDto(Type type, Action action) {
        this.type = type;
        this.action = action;
    }


}
