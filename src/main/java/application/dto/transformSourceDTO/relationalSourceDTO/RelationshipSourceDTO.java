package application.dto.transformSourceDTO.relationalSourceDTO;

import ERDEngine.Domain.Relationship.RelationMappingType;
import application.dto.classifier.Action;

import java.util.List;
import java.util.UUID;

public class RelationshipSourceDTO extends RelationalSourceDTO {
    private String name;
    private final List<ParticipantSourceDTO> dominants;
    private final ParticipantSourceDTO subordinate;
    private final RelationMappingType type;

    public RelationshipSourceDTO(String name, UUID id, Action action, RelationMappingType type,
                                 List<ParticipantSourceDTO> dominants, ParticipantSourceDTO subordinate) {
        super(action, id);
        this.name = name;
        this.type = type;
        this.dominants = dominants;
        this.subordinate = subordinate;
    }

    public String getName() {
        return name;
    }

    public List<ParticipantSourceDTO> getDominants() {
        return dominants;
    }

    public ParticipantSourceDTO getSubordinate() {
        return subordinate;
    }

    public RelationMappingType getType() {
        return type;
    }
}
