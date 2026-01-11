package application.dto;

import application.dto.classifier.Action;
import application.dto.classifier.EntryType;

import java.util.ArrayList;
import java.util.List;

public class RelationshipDTO implements CommandDTO{

    private final String id;
    private final String name;
    private final List<ParticipantDTO> dominators;
    private final ParticipantDTO dominant;
    private final Action action;

    public RelationshipDTO(Builder builder) {
        this.id = builder.id;
        this.name = builder.name;
        this.dominators = builder.dominators;
        this.dominant = builder.dominant;
        this.action = builder.action;
    }

    public static class Builder extends CommandDTOBuilder<Builder>{

        private String id;
        private String name;
        private List<ParticipantDTO> dominators = new ArrayList<>();
        private ParticipantDTO dominant;
        private Action action;

        public Builder id(String id) {this.id=id;return this;}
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
    public Action getAction() {
        return action;
    }

    @Override
    public EntryType getEntryType() {
        return EntryType.RELATIONSHIP;
    }

    @Override
    public String getId() {
        return id;
    }
}
