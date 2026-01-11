package application.dto;

import application.dto.classifier.Action;
import application.dto.classifier.Type;

public class EntityDTO implements CommandDTO{

    private final String name;
    private final Action action;
    private final String id;

    public EntityDTO(Builder builder) {
        this.name = builder.name;
        this.action = builder.action;
        this.id = builder.id;
    }

    public static class Builder extends CommandDTOBuilder<Builder>{
        private String name;
        public Builder name(String name) {
            this.name = name;
            return this;
        }
        @Override protected Builder self() { return this; }
        @Override public EntityDTO build() { return new EntityDTO(this); }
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

    @Override
    public String getId() {
        return id;
    }
}
