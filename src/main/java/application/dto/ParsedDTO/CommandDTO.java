package application.dto.ParsedDTO;

import application.dto.classifier.Action;
import application.dto.classifier.EntryType;

public interface CommandDTO {
    Action getAction();
    EntryType getEntryType();
    int getLineNum();
}
