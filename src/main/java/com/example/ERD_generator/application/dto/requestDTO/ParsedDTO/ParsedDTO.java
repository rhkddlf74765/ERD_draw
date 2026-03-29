package com.example.ERD_generator.application.dto.requestDTO.ParsedDTO;

import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@Getter @Setter
@NoArgsConstructor
@SuperBuilder
public abstract class ParsedDTO {

    private int lineNumber;

    private EntryType entryType;

}
