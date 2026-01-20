package application.dto.ParsedDTO;

import application.dto.classifier.Action;

public abstract class CommandDTOBuilder <T extends CommandDTOBuilder<T>>{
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

    public abstract CommandDTO build();
}
