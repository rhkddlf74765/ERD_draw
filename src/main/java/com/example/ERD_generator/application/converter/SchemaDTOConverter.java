package com.example.ERD_generator.application.converter;

import com.example.ERD_generator.ERDEngine.Domain.Attribute;
import com.example.ERD_generator.ERDEngine.Domain.AttributeTransfer;
import com.example.ERD_generator.ERDEngine.Domain.Constraints.Constraint;
import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipParticipant;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.application.dto.classifier.Action;
import com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.*;
import com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.constraintDTO.ConstraintExportDTO;
import com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.constraintDTO.ConstraintExportDTOFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Component
public class SchemaDTOConverter implements DTOConverter <SchemaElement, SchemaExportDTO> {

    @Override
    public SchemaExportDTO convert(SchemaElement element, Action action) {
        if (element instanceof EntityType){
            return handleEntity((EntityType) element, action);
        }
        else if (element instanceof RelationshipType){
            return handleRelationship((RelationshipType) element, action);
        }
        else if (element instanceof AttributeTransfer){
            Attribute attr = ((AttributeTransfer) element).getAttribute();
            return handleAttribute(attr, action,((AttributeTransfer) element).getEntityId());
        }
        else {
            throw new IllegalArgumentException("Unsupported element type: " + element.getClass());
        }
    }

    private EntityExportDTO handleEntity(EntityType e, Action action) {
        return new EntityExportDTO(
                action,
                e.getId(),
                e.getName()
        );
    }
    private RelationshipExportDTO handleRelationship(RelationshipType rel, Action action) {

        List<ParticipantExportDTO> dominants = new ArrayList<>();
        rel.getDominants().forEach(d -> dominants.add(handleParticipant(d, action)));
        ParticipantExportDTO subordinate = handleParticipant(rel.getSubordinate(), action);

        List<AttributeExportDTO> attributes = new ArrayList<>();
        if (!rel.getMappingType().isNeedsJuctionTable()){
            rel.getAllAttributes().forEach(attr -> attributes.add(handleAttribute(attr, action, subordinate.getId())));
        }

        return new RelationshipExportDTO(
                rel.getName(),
                rel.getId(),
                action,
                rel.getMappingType(),
                dominants,
                subordinate,
                attributes
        );
    }
    private ParticipantExportDTO handleParticipant(RelationshipParticipant p, Action action) {
        return new ParticipantExportDTO(
                p.getEntity().getId(),
                action,
                p.getCardinality(),
                p.getParticipation()
        );
    }
    private AttributeExportDTO handleAttribute(Attribute attribute, Action action, UUID refId) {
        AttributeExportDTO result = new AttributeExportDTO(
                action,
                attribute.getId(),
                attribute.getName(),
                attribute.getType(),
                refId
        );
        attribute.getConstraints().forEach(con -> result.addConstraint(handleConstraint(con)));
        return result;
    }
    private ConstraintExportDTO handleConstraint(Constraint constraint){
        return ConstraintExportDTOFactory.createConstraintDTO(constraint);
    }

}
