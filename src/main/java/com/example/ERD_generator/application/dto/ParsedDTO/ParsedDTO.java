package com.example.ERD_generator.application.dto.ParsedDTO;

import com.example.ERD_generator.application.dto.classifier.Action;
import com.example.ERD_generator.application.dto.classifier.EntryType;

public interface ParsedDTO {
    Action getAction();
    EntryType getEntryType();
    int getLineNum();
}
