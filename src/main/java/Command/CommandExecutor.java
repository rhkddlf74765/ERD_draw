package Command;

import ERDEngine.Domain.Constraints.Constraint;
import ERDEngine.Domain.Relationship.RelationshipParticipant;
import ERDEngine.Service.SchemaService;
import application.dto.*;
import application.dto.constraintDTO.ConstraintDTO;


import java.util.ArrayList;
import java.util.List;

public class CommandExecutor {

    private SchemaService service;
    private CommandContext context;

    public CommandExecutor(SchemaService service, CommandContext context) {
        this.service = service;
        this.context = context;
    }

    public void execute(CommandDTO dto) {
        switch (dto.getEntryType()){
            case ENTITY -> executeEntity((EntityDTO) dto);
            case RELATIONSHIP -> executeRelation((RelationshipDTO) dto);
            case ATTRIBUTE -> executeAttribute((AttributeDTO) dto);
            default -> throw new IllegalArgumentException("Invalid DTO");
        }
    }

    private void executeEntity(EntityDTO dto){
        switch (dto.getAction()){
            case ADD -> addEntity(dto);
            case DELETE -> deleteEntity(dto);
            case UPDATE -> updateEntity(dto);
        }
    }

    private void executeRelation(RelationshipDTO dto){
        switch (dto.getAction()){
            case ADD -> addRelationship(dto);
            case DELETE -> deleteRelationship(dto);
            case UPDATE -> updateRelationship(dto);
        }
    }

    private void executeAttribute(AttributeDTO dto){
        switch (dto.getAction()){
            case ADD -> addAttribute(dto);
            case DELETE -> deleteAttribute(dto);
            case UPDATE -> updateAttribute(dto);
        }
    }

    private void addEntity(EntityDTO dto){
        String id = service.createEntity(dto.getName());
        context.add(id);
    }
    private void deleteEntity(EntityDTO dto){
        String id = context.resolve(dto.getLineNum());
        service.deleteEntity(id);
        context.delete(dto.getLineNum());
    }
    private void updateEntity(EntityDTO dto){}

    private void addRelationship(RelationshipDTO dto){
        List<RelationshipParticipant> dominators = new ArrayList<>();

        for (ParticipantDTO p : dto.getDominators()){
            dominators.add(service.createParticipant(context.resolve(p.getEntityLineNum()),p.getCardi(), p.getParticipation()));
        }

        ParticipantDTO p = dto.getDominant();
        RelationshipParticipant dominant = service.createParticipant(context.resolve(p.getEntityLineNum()),p.getCardi(), p.getParticipation() );

        String id = service.createRelationship(dto.getName(), dominators, dominant);
        context.add(id);
    }
    private void deleteRelationship(RelationshipDTO dto){
        service.deleteRelationship(context.resolve(dto.getLineNum()));
        context.delete(dto.getLineNum());
    }
    private void updateRelationship(RelationshipDTO dto){}

    private void addAttribute(AttributeDTO dto){
        List<Constraint> constraints = new ArrayList<>();
        for (ConstraintDTO c : dto.getConstraints()){
            constraints.add(service.createConstraint(c.getType(), c.getValues()));
        }

        String entityId = context.resolve(dto.getEntityLineNum());
        String id = service.createAttribute(entityId, dto.getName(), dto.getType(), constraints);
        context.add(id);
    }
    private void deleteAttribute(AttributeDTO dto){
        String entityId = context.resolve(dto.getEntityLineNum());
        String id = context.resolve(dto.getLineNum());
        service.deleteAttributeFromEntity(entityId, id);
        context.delete(dto.getLineNum());
    }
    private void updateAttribute(AttributeDTO dto){}
}
