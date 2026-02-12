package com.example.ERD_generator.ERDEngine;

import com.example.ERD_generator.ERDEngine.Domain.Attribute;
import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Service.AttributeService;
import com.example.ERD_generator.ERDEngine.Service.EntityTypeService;
import com.example.ERD_generator.ERDEngine.Service.RelationshipService;
import com.example.ERD_generator.applicationLayer.QueryLineResolver;
import com.example.ERD_generator.ERDEngine.Domain.Constraints.Constraint;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipParticipant;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.Service.SchemaService;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.*;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.parsedConstraintDTO.ParsedConstraintDTO;
import org.springframework.stereotype.Component;


import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Component
public class ErdEngine {

    private final EntityTypeService entityTypeService;
    private final AttributeService attributeService;
    private final RelationshipService relationshipService;

    private final QueryLineResolver resolver;

    public ErdEngine(EntityTypeService entityTypeService, AttributeService attributeService,
                     RelationshipService relationshipService, QueryLineResolver resolver) {
        this.entityTypeService = entityTypeService;
        this.attributeService = attributeService;
        this.relationshipService = relationshipService;
        this.resolver = resolver;
    }

    public SchemaElement add(ParsedDTO dto){

        UUID entryId;

        switch(dto.getEntryType()){
            case ENTITY -> entryId = addEntity((ParsedEntityDTO) dto);
            case RELATIONSHIP -> entryId = addRelationship((ParsedRelationshipDTO) dto);
            case ATTRIBUTE -> entryId = addAttribute((ParsedAttributeDTO) dto);
            default -> throw new IllegalArgumentException("Invalid EntryType: "+dto.getEntryType());
        }

        resolver.add(entryId);

        return service.getEntry(entryId);
    }

    public SchemaElement delete(int lineNum){

        UUID prevEntryId = resolver.resolve(lineNum);
        SchemaElement prevEntry = service.getEntry(prevEntryId);

        if (prevEntry instanceof EntityType){

            try {
                UUID nextId = resolver.resolve(lineNum+1);

                while (service.getEntry(nextId) instanceof Attribute){
                    delete(lineNum+1);
                    nextId = resolver.resolve(lineNum+1);

                }
            } catch (Exception e){
                System.out.println(e.getMessage());
            }
            service.deleteEntity(prevEntryId);
        }
        else if (prevEntry instanceof Attribute){

            service.deleteAttribute(prevEntryId);
        }
        else if (prevEntry instanceof RelationshipType){
            service.deleteRelationship(prevEntryId);
        }
        else {
            throw new IllegalArgumentException("[delete] Invalid EntryType: " + prevEntry);
        }

        resolver.delete(lineNum);
        return prevEntry;
    }

    private EntityType addEntity(ParsedEntityDTO dto){
        return );
    }

    private UUID addRelationship(ParsedRelationshipDTO dto){
        List<RelationshipParticipant> dominants = new ArrayList<>();

        for (ParsedParticipantDTO p : dto.getDominants()){
            dominants.add(service.createParticipant(resolver.resolve(p.getEntityLineNum()),p.getCardi(), p.getParticipation()));
        }

        ParsedParticipantDTO p = dto.getSubordinate();
        RelationshipParticipant subordinate = service.createParticipant(resolver.resolve(p.getEntityLineNum()),p.getCardi(), p.getParticipation() );

        return service.createRelationship(dto.getName(), dominants, subordinate);
    }

    private UUID addAttribute(ParsedAttributeDTO dto){
        List<Constraint> constraints = new ArrayList<>();
        for (ParsedConstraintDTO c : dto.getConstraints()){
            constraints.add(service.createConstraint(c.getType(), c.getValues()));
        }

        UUID entityId = resolver.resolve(dto.getEntityLineNum());
        return service.createAttribute(entityId, dto.getName(), dto.getType(), constraints);
    }
}
