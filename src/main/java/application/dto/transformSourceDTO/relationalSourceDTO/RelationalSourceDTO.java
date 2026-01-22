package application.dto.transformSourceDTO.relationalSourceDTO;

import application.dto.classifier.Action;
import application.dto.transformSourceDTO.TransformSourceDTO;

import java.util.UUID;

public class RelationalSourceDTO implements TransformSourceDTO {
    protected final Action action;
    protected final UUID id;

    public RelationalSourceDTO(Action action, UUID id) {
        this.action = action;
        this.id = id;
    }

    public Action getAction() {
        return action;
    }
    public UUID getId() {
        return id;
    }
}
