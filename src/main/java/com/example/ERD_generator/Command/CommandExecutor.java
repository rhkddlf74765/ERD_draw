package com.example.ERD_generator.Command;

import com.example.ERD_generator.ERDEngine.Domain.Constraints.Constraint;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipParticipant;
import com.example.ERD_generator.ERDEngine.Service.SchemaService;
import application.dto.ParsedDTO.*;
import com.example.ERD_generator.application.dto.ParsedDTO.*;
import com.example.ERD_generator.application.dto.ParsedDTO.parsedConstraintDTO.ParsedConstraintDTO;


import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class CommandExecutor {

    private final SchemaService service;
    private final CommandContext context;

    public CommandExecutor(SchemaService service, CommandContext context) {
        this.service = service;
        this.context = context;
    }

    public void execute(ParsedDTO dto) {
        switch (dto.getEntryType()){
            case ENTITY -> executeEntity((ParsedEntityDTO) dto);
            case RELATIONSHIP -> executeRelation((ParsedRelationshipDTO) dto);
            case ATTRIBUTE -> executeAttribute((ParsedAttributeDTO) dto);
            default -> throw new IllegalArgumentException("Invalid DTO");
        }
    }

    private void executeEntity(ParsedEntityDTO dto){
        switch (dto.getAction()){
            case ADD -> addEntity(dto);
            case DELETE -> deleteEntity(dto);
            case UPDATE -> updateEntity(dto);
        }
    }

    private void executeRelation(ParsedRelationshipDTO dto){
        switch (dto.getAction()){
            case ADD -> addRelationship(dto);
            case DELETE -> deleteRelationship(dto);
            case UPDATE -> updateRelationship(dto);
        }
    }

    private void executeAttribute(ParsedAttributeDTO dto){
        switch (dto.getAction()){
            case ADD -> addAttribute(dto);
            case DELETE -> deleteAttribute(dto);
            case UPDATE -> updateAttribute(dto);
        }
    }

    private void addEntity(ParsedEntityDTO dto){
        UUID id = service.createEntity(dto.getName());
        context.add(id);
    }
    private void deleteEntity(ParsedEntityDTO dto){
        UUID id = context.resolve(dto.getLineNum());
        service.deleteEntity(id);
        context.delete(dto.getLineNum());
    }
    private void updateEntity(ParsedEntityDTO dto){}

    private void addRelationship(ParsedRelationshipDTO dto){
        List<RelationshipParticipant> dominants = new ArrayList<>();

        for (ParsedParticipantDTO p : dto.getDominants()){
            dominants.add(service.createParticipant(context.resolve(p.getEntityLineNum()),p.getCardi(), p.getParticipation()));
        }

        ParsedParticipantDTO p = dto.getSubordinate();
        RelationshipParticipant subordinate = service.createParticipant(context.resolve(p.getEntityLineNum()),p.getCardi(), p.getParticipation() );

        UUID id = service.createRelationship(dto.getName(), dominants, subordinate);
        context.add(id);
    }
    private void deleteRelationship(ParsedRelationshipDTO dto){
        service.deleteRelationship(context.resolve(dto.getLineNum()));
        context.delete(dto.getLineNum());
    }
    private void updateRelationship(ParsedRelationshipDTO dto){}

    private void addAttribute(ParsedAttributeDTO dto){
        List<Constraint> constraints = new ArrayList<>();
        for (ParsedConstraintDTO c : dto.getConstraints()){
            constraints.add(service.createConstraint(c.getType(), c.getValues()));
        }

        UUID entityId = context.resolve(dto.getEntityLineNum());
        UUID id = service.createAttribute(entityId, dto.getName(), dto.getType(), constraints);
        context.add(id);
    }
    private void deleteAttribute(ParsedAttributeDTO dto){
        UUID entityId = context.resolve(dto.getEntityLineNum());
        UUID id = context.resolve(dto.getLineNum());
        service.deleteAttributeFromEntity(entityId, id);
        context.delete(dto.getLineNum());
    }
    private void updateAttribute(ParsedAttributeDTO dto){}
}
