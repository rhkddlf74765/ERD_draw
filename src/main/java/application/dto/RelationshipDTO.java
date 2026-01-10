package application.dto;

import application.dto.classifier.Action;
import application.dto.classifier.Type;
import application.dto.ParticipantDTO;

import java.util.List;

public class RelationshipDTO implements CommandDTO{

    private final List<ParticipantDTO> dominator;
    private final ParticipantDTO dominant;
    private final Action action;

    public RelationshipDTO(List<ParticipantDTO> dominator, ParticipantDTO dominant, Action action) {
        this.dominator = dominator;
        this.dominant = dominant;
        this.action = action;
    }

    public List<ParticipantDTO> getDominator() {
        return dominator;
    }

    public ParticipantDTO getDominant() {
        return dominant;
    }

    @Override
    public Action getAction() {
        return action;
    }

    @Override
    public Type getType() {
        return Type.RELATIONSHIP;
    }
}
