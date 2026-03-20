package com.example.ERD_generator.application.converter;

import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.ERDEngine.Domain.Constraints.Constraint;
import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipParticipant;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.Domain.attribute.CompositeAttribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.MultiAttribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.SingleAttribute;
import com.example.ERD_generator.application.dto.requestDTO.classifier.Action;
import com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.*;
import com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.attributeExportDTO.AttributeExportDTO;
import com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.attributeExportDTO.CompositeAttributeExportDTO;
import com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.attributeExportDTO.MultivaluedAttributeExportDTO;
import com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.attributeExportDTO.SingleAttributeExportDTO;
import com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.constraintDTO.ConstraintExportDTO;
import com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.constraintDTO.ConstraintExportDTOFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

//@Component
//public class SchemaDTOConverter implements DTOConverter <SchemaElement, SchemaExportDTO> {
//
//    @Override
//    public SchemaExportDTO convert(SchemaElement element, Action action) {
//        if (element instanceof EntityType entity){
//            return handleEntity(entity, action);
//        }
//        else if (element instanceof RelationshipType rel){
//            return handleRelationship(rel, action);
//        }
//        else if (element instanceof AttributeTransfer attrTransfer){
//
//            Attribute attr = attrTransfer.getAttribute();
//            Long parentId = attrTransfer.getParentId();
//
//            return handleAttribute(attr, action, parentId);
//        }
//        else {
//            throw new IllegalArgumentException("Unsupported element type: " + element.getClass());
//        }
//    }
//
//    private EntityExportDTO handleEntity(EntityType e, Action action) {
//        return new EntityExportDTO(
//                action,
//                e.getId(),
//                e.getName()
//        );
//    }
//    private RelationshipExportDTO handleRelationship(RelationshipType rel, Action action) {
//
//        List<ParticipantExportDTO> participantDTOS = new ArrayList<>();
//        rel.getParticipants().forEach(participant -> participantDTOS.add(handleParticipant(participant, action)));
//
//        List<ParticipantExportDTO> dominants = rel.getDominants().stream()
//                .map(p -> handleParticipant(p, action))
//                .toList();
//
//        ParticipantExportDTO subordinate = handleParticipant(rel.getSubordinate(), action);
//
//        List<AttributeExportDTO> attributes = new ArrayList<>();
//
//        // 관계를 매핑할 때 새로운 테이블 생성이 필요하지 않은 경우 관계에 속해있는 속성들은 전부 FK가 생성되는 테이블에 생성/삭제 되어야 한다.
//        if (!rel.getMappingType().isNeedsJuctionTable()){
//            rel.getAttributes().forEach(attr -> attributes.add(handleAttribute(attr, action, subordinate.getId())));
//        }
//        else {
//            rel.getAttributes().forEach(attr -> attributes.add(handleAttribute(attr, action, rel.getId())));
//        }
//
//        return new RelationshipExportDTO(
//                rel.getName(),
//                rel.getId(),
//                action,
//                rel.getMappingType(),
//                dominants,
//                subordinate,
//                attributes
//        );
//    }
//    private ParticipantExportDTO handleParticipant(RelationshipParticipant p, Action action) {
//        return new ParticipantExportDTO(
//                p.getEntity().getId(),
//                action,
//                p.getCardinality(),
//                p.getParticipation()
//        );
//    }
//    private AttributeExportDTO handleAttribute(Attribute attribute, Action action, Long parentId) {
//
//        if (attribute instanceof CompositeAttribute compositeAttr) {
//
//            CompositeAttributeExportDTO result = new CompositeAttributeExportDTO(
//                    action,
//                    compositeAttr.getId(),
//                    compositeAttr.getName(),
//                    parentId
//                    );
//
//            List<AttributeExportDTO> childs = new ArrayList<>();
//            compositeAttr.getChildAttributes().forEach(child -> childs.add(handleAttribute(child, action, parentId)));
//            result.setChilds(childs);
//            return result;
//        }
//        else if (attribute instanceof MultiAttribute multiAttr) {
//            MultivaluedAttributeExportDTO result = new MultivaluedAttributeExportDTO(
//                    action,
//                    multiAttr.getId(),
//                    multiAttr.getName(),
//                    multiAttr.getDataType(),
//                    parentId
//                    );
//            List<ConstraintExportDTO> constraints = new ArrayList<>();
//
//            multiAttr.getConstraints()
//                    .forEach(con -> constraints.add(handleConstraint(con)));
//            result.setConstraints(constraints);
//            return result;
//        }
//        else if (attribute instanceof SingleAttribute singleAttr){
//
//            SingleAttributeExportDTO result = new SingleAttributeExportDTO(
//                    action,
//                    singleAttr.getId(),
//                    singleAttr.getName(),
//                    singleAttr.getDataType(),
//                    parentId
//            );
//
//            List<ConstraintExportDTO> constraints = new ArrayList<>();
//
//            singleAttr.getConstraints()
//                    .forEach(con -> constraints.add(handleConstraint(con)));
//            result.setConstraints(constraints);
//            return result;
//        }
//        else {
//            throw new IllegalArgumentException("Unsupported attribute type: " + attribute.getClass());
//        }
//    }
//    private ConstraintExportDTO handleConstraint(Constraint constraint){
//        return ConstraintExportDTOFactory.createConstraintDTO(constraint);
//    }
//
//}
