package application.dto;

import application.dto.classifier.Action;
import application.dto.classifier.EntryType;
import common.type.Cardinality;
import common.type.Participation;

public class ParticipantDTO implements CommandDTO{

    private final String id;
    private final Action action;
    private final String entityName;
    private final Cardinality cardi;
    private final Participation participation;

    public ParticipantDTO(Builder builder) {
        this.entityName = builder.entityName;
        this.id = builder.id;
        this.action = builder.action;
        this.cardi = builder.cardi;
        this.participation = builder.participation;
    }

    public static class Builder extends CommandDTOBuilder<Builder>{
        private String entityName;
        private Cardinality cardi;
        private Participation participation;

        public Builder entityName(String entityName) {this.entityName = entityName;return this;}
        public Builder cardi(Cardinality cardi) {this.cardi = cardi; return this;}
        public Builder participation(Participation participation) {this.participation = participation;return this;}

        @Override
        protected Builder self() {
            return this;
        }

        @Override
        public ParticipantDTO build() {
            return new ParticipantDTO(this);
        }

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
    public String getId() {
        return id;
    }


    public Cardinality getCardi() {
        return cardi;
    }

    public Participation getParticipation() {
        return participation;
    }

    public String getEntityName() {return entityName;}
}
