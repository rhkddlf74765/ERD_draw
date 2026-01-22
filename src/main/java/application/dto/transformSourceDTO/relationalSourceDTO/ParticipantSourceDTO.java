package application.dto.transformSourceDTO.relationalSourceDTO;

import application.dto.classifier.Action;
import common.type.Cardinality;
import common.type.Participation;

import java.util.UUID;

public class ParticipantSourceDTO extends RelationalSourceDTO{

    public ParticipantSourceDTO(UUID entityId, Action action ) {
        super(action, entityId);
    }

}
