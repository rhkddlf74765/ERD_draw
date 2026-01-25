package com.example.ERD_generator.application.dto.ParsedDTO;

import com.example.ERD_generator.application.dto.classifier.Action;
import com.example.ERD_generator.application.dto.classifier.EntryType;

import java.util.ArrayList;
import java.util.List;

public class ParsedRelationshipDTO implements ParsedDTO {

    private final int lineNum;
    private final String name;
    private final List<ParsedParticipantDTO> dominants;
    private final ParsedParticipantDTO subordinate;
    private final Action action;

    public ParsedRelationshipDTO(Builder builder) {
        this.lineNum = builder.lineNum;
        this.name = builder.name;
        this.dominants = builder.dominants;
        this.subordinate = builder.subordinate;
        this.action = builder.action;
    }

    public static class Builder extends ParsedDTOBuilder<Builder> {

        private String name;
        private List<ParsedParticipantDTO> dominants = new ArrayList<>();
        private ParsedParticipantDTO subordinate;
        private Action action;

        public Builder name(String name) {this.name=name;return this;}
        public Builder addDominant(ParsedParticipantDTO dominant) {this.dominants.add(dominant); return this;}
        public Builder subordinate(ParsedParticipantDTO subordinate) {this.subordinate = subordinate; return this;}
        public Builder action(Action action) {this.action = action; return this;}

        @Override
        protected Builder self() {
            return this;
        }

        @Override
        public ParsedRelationshipDTO build() {
            return new ParsedRelationshipDTO(this);
        }
    }

    public List<ParsedParticipantDTO> getDominants() {
        return dominants;
    }

    public ParsedParticipantDTO getSubordinate() {
        return subordinate;
    }

    public String getName(){
        return name;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("[RelationshipDTO] name = ").append(name).append("\nline = ").append(lineNum).append("\naction = ").append(action)
                .append("\ndominants : \n    ").append(dominants).append("\n").append("subordinate : \n    ").append(subordinate).append("\n");
        return sb.toString();
    }

    @Override
    public Action getAction() {
        return action;
    }

    @Override
    public EntryType getEntryType() {
        return EntryType.RELATIONSHIP;
    }

    @Override
    public int getLineNum() {
        return lineNum;
    }
}
