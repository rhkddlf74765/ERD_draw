package application.dto.transformSourceDTO.relationalSourceDTO;

import application.dto.classifier.Action;

import java.util.UUID;

public class EntitySourceDTO extends RelationalSourceDTO {
    private String name;

    public EntitySourceDTO(Action action, UUID id, String name) {
        super(action, id);
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

}
