package com.example.ERD_generator.application.dto.ParsedDTO;

import com.example.ERD_generator.application.dto.classifier.Action;
import com.example.ERD_generator.application.dto.classifier.EntryType;

public class ParsedEntityDTO implements ParsedDTO {

    private final String name;
    private final Action action;
    private final int lineNum;

    public ParsedEntityDTO(Builder builder) {
        this.name = builder.name;
        this.action = builder.action;
        this.lineNum = builder.lineNum;
    }

    public static class Builder extends ParsedDTOBuilder<Builder> {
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
        @Override public ParsedEntityDTO build() { return new ParsedEntityDTO(this); }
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
