package application.dto;

import application.dto.classifier.Action;
import application.dto.classifier.EntryType;

import java.util.ArrayList;
import java.util.List;

public class RelationshipDTO implements CommandDTO{

    private final int lineNum;
    private final String name;
    private final List<ParticipantDTO> dominators;
    private final ParticipantDTO dominant;
    private final Action action;

    public RelationshipDTO(Builder builder) {
        this.lineNum = builder.lineNum;
        this.name = builder.name;
        this.dominators = builder.dominators;
        this.dominant = builder.dominant;
        this.action = builder.action;
    }

    public static class Builder extends CommandDTOBuilder<Builder>{

        private String name;
        private List<ParticipantDTO> dominators = new ArrayList<>();
        private ParticipantDTO dominant;
        private Action action;

        public Builder name(String name) {this.name=name;return this;}
        public Builder addDominator(ParticipantDTO dominator) {this.dominators.add(dominator); return this;}
        public Builder dominant(ParticipantDTO dominant) {this.dominant = dominant; return this;}

        @Override
        protected Builder self() {
            return this;
        }

        @Override
        public RelationshipDTO build() {
            return new RelationshipDTO(this);
        }
    }

    public List<ParticipantDTO> getDominators() {
        return dominators;
    }

    public ParticipantDTO getDominant() {
        return dominant;
    }

    public String getName(){
        return name;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("[RelationshipDTO] name = ").append(name).append("\nline = ").append(lineNum).append("\naction = ").append(action)
                .append("\ndominators : \n    ").append(dominators).append("\n").append("dominant : \n    ").append(dominant).append("\n");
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
