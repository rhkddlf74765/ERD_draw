package application.dto;

import application.dto.classifier.Action;

public abstract class CommandDTOBuilder <T extends CommandDTOBuilder<T>>{
    protected Action action;
    protected String id;

    protected abstract T self();

    public T action(Action action){
        this.action = action;
        return self();
    }

    public T id(String id){
        this.id = id;
        return self();
    }

    public abstract CommandDTO build();
}
