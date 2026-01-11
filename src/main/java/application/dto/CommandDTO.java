package application.dto;

import application.dto.classifier.Action;
import application.dto.classifier.Type;

public interface CommandDTO {
    Action getAction();
    Type getType();
    String getId();
}
