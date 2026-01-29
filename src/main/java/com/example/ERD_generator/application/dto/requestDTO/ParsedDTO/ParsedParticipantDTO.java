package com.example.ERD_generator.application.dto.requestDTO.ParsedDTO;

import com.example.ERD_generator.common.type.Cardinality;
import com.example.ERD_generator.common.type.Participation;

public class ParsedParticipantDTO {

    private final int entityLineNum;
    private final Cardinality cardi;
    private final Participation participation;

    public ParsedParticipantDTO(int entityLineNum, Cardinality cardi, Participation participation) {
        this.entityLineNum = entityLineNum;
        this.cardi = cardi;
        this.participation = participation;
    }


    @Override
    public String toString(){
        String cardin = null;
        String parti = null;
        if (cardi.equals(Cardinality.ONE)) cardin = "one";
        if (cardi.equals(Cardinality.MANY)) cardin = "many";
        if (participation.equals(Participation.TOTAL)) parti = "total";
        if (participation.equals(Participation.PARTIAL)) parti = "partial";
        StringBuilder sb = new StringBuilder();
        sb.append("[ParticipantDTO] participant EntityLine = ").append(entityLineNum).append("\n")
                .append("cardi = ").append(cardin).append("\n").append("participation = ").append(parti).append("\n");
        return sb.toString();
    }

    public Cardinality getCardi() {
        return cardi;
    }

    public Participation getParticipation() {
        return participation;
    }

    public int getEntityLineNum() {return entityLineNum;}
}
