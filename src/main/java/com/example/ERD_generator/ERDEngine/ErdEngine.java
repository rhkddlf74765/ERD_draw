package com.example.ERD_generator.ERDEngine;

import com.example.ERD_generator.ERDEngine.Domain.Attribute;
import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Repository.SchemaElementRepository;
import com.example.ERD_generator.ERDEngine.Service.AttributeService;
import com.example.ERD_generator.ERDEngine.Service.EntityTypeService;
import com.example.ERD_generator.ERDEngine.Service.RelationshipService;
import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import com.example.ERD_generator.applicationLayer.QueryLineResolver;
import com.example.ERD_generator.ERDEngine.Domain.Constraints.Constraint;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipParticipant;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.*;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.parsedConstraintDTO.ParsedConstraintDTO;
import com.example.ERD_generator.common.ConstraintFactory;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;


import java.util.List;

@Component
@RequiredArgsConstructor
public class ErdEngine {

    private final EntityTypeService entityTypeService;
    private final AttributeService attributeService;
    private final RelationshipService relationshipService;
    private final SchemaElementRepository schemaElementRepository;
    private final QueryLineResolver resolver;


    @Transactional
    public SchemaElement add(ParsedDTO dto){

        SchemaElement element;

        switch(dto.getEntryType()){
            case ENTITY -> element = addEntity((ParsedEntityDTO) dto);
            case RELATIONSHIP -> element = addRelationship((ParsedRelationshipDTO) dto);
            case ATTRIBUTE -> element = addAttribute((ParsedAttributeDTO) dto);
            default -> throw new IllegalArgumentException("Invalid EntryType: "+dto.getEntryType());
        }

        resolver.autoSave(element.getId());

        return element;
    }

    @Transactional
    public void update(ParsedDTO dto, int lineNum){

        // get Entry by line number
        Long existingId = resolver.resolve(lineNum);
        SchemaElement existing = getEntry(existingId);

        // type checking
        // 변경하고자 하는 엔트리의 타입이 전달된 dto가 가리키는 타입과 다를 경우 오류 발생
        EntryType dtoType = dto.getEntryType();
        if (!existing.getEntryType().equals(dtoType)){
            throw new IllegalArgumentException("Type mismatch");
        }

        // service 계층을 호출하여 update 로직 실행

        switch (existing.getEntryType()){
            case ENTITY -> entityTypeService.updateEntityType(existingId, ((ParsedEntityDTO) dto).getName());
            case RELATIONSHIP -> {
                // delete and create
                relationshipService.deleteRelationship(existingId);

                RelationshipType rel = addRelationship((ParsedRelationshipDTO) dto);

                resolver.updateMapping(lineNum, rel.getId());
            }
            case ATTRIBUTE -> {

                // get existing parent
                // this is the new parent
                Long newParentId = resolver.resolve(((ParsedAttributeDTO) dto).getParentLineNum());
                SchemaElement newParent = getEntry(newParentId);

                // create constraints
                List<Constraint> constraints = ((ParsedAttributeDTO) dto).getConstraints().stream()
                        .map(this::createConstraint)
                        .toList();

                // change the field values
                attributeService.updateAttribute(existingId, newParent,
                        ((ParsedAttributeDTO) dto).getName(), ((ParsedAttributeDTO) dto).getAttributeType(), constraints);
            }
        }
    }

    public SchemaElement getEntry(Long entryId) {
        return schemaElementRepository.findById(entryId)
                .orElseThrow(() -> new IllegalArgumentException("Invalid EntryId: "+entryId));
    }

    @Transactional
    public SchemaElement delete(int lineNum){

        // get Entry
        Long prevEntryId = resolver.resolve(lineNum);
        SchemaElement prevEntry = getEntry(prevEntryId);

        if (prevEntry instanceof EntityType){
            entityTypeService.deleteEntityType(prevEntryId);
        }
        else if (prevEntry instanceof Attribute){
            attributeService.deleteAttribute(prevEntryId);
        }
        else if (prevEntry instanceof RelationshipType){
            relationshipService.deleteRelationship(prevEntryId);
        }
        else {
            throw new IllegalArgumentException("[delete] Invalid EntryType: " + prevEntry);
        }

        resolver.delete(lineNum);
        return prevEntry;
    }

    private EntityType addEntity(ParsedEntityDTO dto){
        return entityTypeService.createEntityType(dto.getName());
    }

    private RelationshipType addRelationship(ParsedRelationshipDTO dto){
        List<RelationshipParticipant> participants = dto.getParticipantDTOS().stream()
                .map(this::createParticipant)
                .toList();

        return relationshipService.createRelationship(dto.getName(), participants);
    }

    public SchemaElement getParentForAttribute(Long attributeId){
        return attributeService.getParent(attributeId);
    }

    public RelationshipParticipant createParticipant(ParsedParticipantDTO dto) {

        // check if ParticipantDTO is pointing EntityType
        int entityLineNum = dto.getEntityLineNum();
        Long entityId = resolver.resolve(entityLineNum);

        SchemaElement element = getEntry(entityId);

        if (!(element instanceof  EntityType entity)){
            throw new IllegalArgumentException("participantDTO does not point to EntityType. linenum: "+entityLineNum);
        }

        return new RelationshipParticipant(
                dto.getCardi(),
                entity,
                dto.getParticipation()
        );

    }

    @Transactional
    protected Attribute addAttribute(ParsedAttributeDTO dto){

        // create constraints
        List<Constraint> constraints = dto.getConstraints().stream()
                .map(this::createConstraint)
                .toList();


        // resolve parent
        Long parentId = resolver.resolve(dto.getParentLineNum());
        SchemaElement parent = getEntry(parentId);

        // create attribute
        return attributeService.createAttribute(parent, dto.getName(), dto.getAttributeType(), constraints);
    }

    private Constraint createConstraint(ParsedConstraintDTO dto){
        return ConstraintFactory.createConstraint(dto.getType(), dto.getValues());
    }

    private EntryType getDtoTargetType(ParsedDTO dto){
        if (dto instanceof ParsedEntityDTO){
            return EntryType.ENTITY;
        }
        else if (dto instanceof ParsedRelationshipDTO){
            return EntryType.RELATIONSHIP;
        }
        else if (dto instanceof ParsedAttributeDTO){
            return EntryType.ATTRIBUTE;
        }

        throw new IllegalArgumentException("[getDtoTargetType] Invalid EntryType: " + dto.getEntryType());
    }

}
