package com.example.ERD_generator.application.dto.requestDTO.ParsedDTO;

import com.example.ERD_generator.common.type.Cardinality;
import com.example.ERD_generator.common.type.Participation;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.SuperBuilder;

@Getter
@Builder
@RequiredArgsConstructor
public class ParsedParticipantDTO{

    private final String entityName;
    private final Cardinality cardi;
    private final Participation participation;

    @Override
    public String toString(){
        String cardin = null;
        String parti = null;
        if (cardi.equals(Cardinality.ONE)) cardin = "one";
        if (cardi.equals(Cardinality.MANY)) cardin = "many";
        if (participation.equals(Participation.TOTAL)) parti = "total";
        if (participation.equals(Participation.PARTIAL)) parti = "partial";
        StringBuilder sb = new StringBuilder();
        sb.append("[ParticipantDTO] participant EntityName = ").append(entityName).append("\n")
                .append("cardi = ").append(cardin).append("\n").append("participation = ").append(parti).append("\n");
        return sb.toString();
    }

}
