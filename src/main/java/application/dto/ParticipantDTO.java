package application.dto;

import common.type.Cardinality;
import common.type.Participation;

public class ParticipantDTO {

    private final Cardinality cardi;
    private final Participation participation;

    public ParticipantDTO(Cardinality cardi, Participation participation) {
        this.cardi = cardi;
        this.participation = participation;
    }

    public Cardinality getCardi() {
        return cardi;
    }

    public Participation getParticipation() {
        return participation;
    }
}
