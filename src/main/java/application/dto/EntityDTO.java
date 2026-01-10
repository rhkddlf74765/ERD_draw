package application.dto;

import application.dto.classifier.Action;
import application.dto.classifier.Type;

public class EntityDTO implements CommandDTO{

    private final String name;
    private final Action action;

    public EntityDTO(String name, Action action) {
        this.name = name;
        this.action = action;
    }

    public String getName() {
        return name;
    }

    @Override
    public Action getAction() {
        return action;
    }

    @Override
    public Type getType() {
        return Type.ENTITY;
    }
}
