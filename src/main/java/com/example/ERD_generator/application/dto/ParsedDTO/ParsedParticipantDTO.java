package com.example.ERD_generator.application.dto.ParsedDTO;

import com.example.ERD_generator.application.dto.classifier.Action;
import com.example.ERD_generator.application.dto.classifier.EntryType;
import com.example.ERD_generator.common.type.Cardinality;
import com.example.ERD_generator.common.type.Participation;

public class ParsedParticipantDTO implements ParsedDTO {

    private final int lineNum;
    private final Action action;
    private final int entityLineNum;
    private final Cardinality cardi;
    private final Participation participation;

    public ParsedParticipantDTO(Builder builder) {
        this.entityLineNum = builder.entityLineNum;
        this.lineNum = builder.lineNum;
        this.action = builder.action;
        this.cardi = builder.cardi;
        this.participation = builder.participation;
    }

    public static class Builder extends ParsedDTOBuilder<Builder> {
        private int entityLineNum;
        private Action action;
        private Cardinality cardi;
        private Participation participation;

        public Builder entityLineNum(int entityLineNum) {this.entityLineNum = entityLineNum;return this;}
        public Builder cardi(Cardinality cardi) {this.cardi = cardi; return this;}
        public Builder participation(Participation participation) {this.participation = participation;return this;}
        public Builder action(Action action) {this.action = action; return this;}

        @Override
        protected Builder self() {
            return this;
        }

        @Override
        public ParsedParticipantDTO build() {
            return new ParsedParticipantDTO(this);
        }

    }

    @Override
    public String toString(){
        String cardin = null;
        String parti = null;
        if (cardi.equals(Cardinality.ONE)) cardin = "one";
        if (cardi.equals(Cardinality.MANY)) cardin = "many";
        if (participation.equals(Participation.TOTAL)) parti = "total";
        if (participation.equals(Participation.PARTIAL)) parti = "partial";
        StringBuilder sb = new StringBuilder();
        sb.append("[ParticipantDTO] participant EntityLine = ").append(entityLineNum).append("\nline = ").append(lineNum).append("\naction = ").append(action).append("\n")
                .append("cardi = ").append(cardin).append("\n").append("participation = ").append(parti).append("\n");
        return sb.toString();
    }

    @Override
    public Action getAction() {
        return action;
    }

    @Override
    public EntryType getEntryType() {
        return EntryType.PARTICIPANT;
    }

    @Override
    public int getLineNum() {
        return lineNum;
    }

    public Cardinality getCardi() {
        return cardi;
    }

    public Participation getParticipation() {
        return participation;
    }

    public int getEntityLineNum() {return entityLineNum;}
}
