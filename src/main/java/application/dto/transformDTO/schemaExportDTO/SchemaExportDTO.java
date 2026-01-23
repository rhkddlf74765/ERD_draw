package application.dto.transformDTO.schemaExportDTO;

import application.dto.classifier.Action;
import application.dto.transformDTO.TransformDTO;

import java.util.UUID;

public class SchemaExportDTO extends TransformDTO {
    protected final Action action;
    protected final UUID id;

    public SchemaExportDTO(Action action, UUID id) {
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
