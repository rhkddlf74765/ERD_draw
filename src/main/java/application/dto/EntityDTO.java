package application.dto;

import application.dto.classifier.Action;
import application.dto.classifier.EntryType;

public class EntityDTO implements CommandDTO{

    private final String name;
    private final Action action;
    private final int lineNum;

    public EntityDTO(Builder builder) {
        this.name = builder.name;
        this.action = builder.action;
        this.lineNum = builder.lineNum;
    }

    public static class Builder extends CommandDTOBuilder<Builder>{
        private String name;
        public Builder name(String name) {
            this.name = name;
            return this;
        }
        public Builder action(Action action) {
            this.action = action;
            return this;
        }
        @Override protected Builder self() { return this; }
        @Override public EntityDTO build() { return new EntityDTO(this); }
    }

    public String getName() {
        return name;
    }

    @Override
    public String toString(){
        StringBuilder sb = new StringBuilder();
        sb.append("[EntityDTO]\n name = ").append(name).append("\n action = ").append(action).append("\n Line = ").append(lineNum);
        return sb.toString();
    }

    @Override
    public Action getAction() {
        return action;
    }

    @Override
    public EntryType getEntryType() {
        return EntryType.ENTITY;
    }

    @Override
    public int getLineNum() {
        return lineNum;
    }
}
