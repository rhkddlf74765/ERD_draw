package com.example.ERD_generator.applicationLayer;

import com.example.ERD_generator.ERDEngine.Domain.Attribute;
import com.example.ERD_generator.ERDEngine.Domain.AttributeTransfer;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.ErdEngine;
import com.example.ERD_generator.ERDEngine.Repository.SchemaElementRepository;
import com.example.ERD_generator.application.Transformer.EtoRTransformer;
import com.example.ERD_generator.application.converter.SchemaDTOConverter;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedDTO;
import com.example.ERD_generator.application.dto.requestDTO.classifier.Action;
import com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.SchemaExportDTO;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class SchemaManager {
    private final ErdEngine erdEngine;
    private final SchemaElementRepository schemaElementRepository;
    private final SchemaDTOConverter schemaDTOConverter;
    private final EtoRTransformer etoRTransformer;

    public SchemaManager(ErdEngine erdEngine, SchemaElementRepository schemaElementRepository,SchemaDTOConverter schemaDTOConverter,
                         EtoRTransformer etoRTransformer,QueryLineResolver queryLineResolver) {
        this.erdEngine = erdEngine;
        this.schemaElementRepository = schemaElementRepository;
        this.schemaDTOConverter = schemaDTOConverter;
        this.etoRTransformer = etoRTransformer;
    }
    public void handleSchemaCreation(ParsedDTO parsedDTO, int lineNumber){
        SchemaElement schema = erdEngine.add(parsedDTO);

        if (schema instanceof Attribute){
            UUID parentId = schemaElementRepository.getParentIdForAttribute(schema.getId());
            SchemaElement parent = schemaElementRepository.getById(parentId);
            if (parent instanceof RelationshipType){
                if (!((RelationshipType) parent).getMappingType().isNeedsJuctionTable()){
                    parentId = ((RelationshipType) parent).getSubordinate().getEntity().getId();
                }
            }
            schema = new AttributeTransfer((Attribute) schema, parentId);
        }

        SchemaExportDTO schemaDTO = schemaDTOConverter.convert(schema, Action.ADD);
        etoRTransformer.transform(schemaDTO);
    }

    public void handleSchemaUpdate(ParsedDTO parsedDTO, int lineNumber){

    }

    public void handleSchemaDeletion(int lineNumber){
        SchemaElement schema = erdEngine.delete(lineNumber);

        if (schema instanceof Attribute){

            schema = new AttributeTransfer((Attribute) schema, null);
        }
        SchemaExportDTO schemaDTO = schemaDTOConverter.convert(schema, Action.DELETE);

        etoRTransformer.transform(schemaDTO);
    }

//    public void executeInternalLogic(ParsedDTO parsedDTO, Action action, int lineNumber) {
//
//        SchemaElement schema;
//
//        switch (action) {
//            case ADD -> {
//                schema = erdEngine.add(parsedDTO);
//
//                if (schema instanceof Attribute){
//                    UUID parentId = schemaElementRepository.getParentIdForAttribute(schema.getId());
//                    SchemaElement parent = schemaElementRepository.getById(parentId);
//                    if (parent instanceof RelationshipType){
//                        if (!((RelationshipType) parent).getMappingType().isNeedsJuctionTable()){
//                            parentId = ((RelationshipType) parent).getSubordinate().getEntity().getId();
//                        }
//                    }
//                    AttributeTransfer wrapAttr = new AttributeTransfer((Attribute) schema, parentId);
//                    schema = wrapAttr;
//                }
//
//                SchemaExportDTO schemaDTO = schemaDTOConverter.convert(schema, Action.ADD);
//                etoRTransformer.transform(schemaDTO);
//            }
//            case UPDATE -> {
//
//
//            }
//            case DELETE -> {
//                schema = erdEngine.delete(lineNumber);
//
//                if (schema instanceof Attribute){
//
//                    AttributeTransfer wrapAttr = new AttributeTransfer((Attribute) schema, null);
//                    schema = wrapAttr;
//                }
//                SchemaExportDTO schemaDTO = schemaDTOConverter.convert(schema, Action.DELETE);
//
//                etoRTransformer.transform(schemaDTO);
//            }
//            default -> {throw new IllegalStateException("Unexpected action : " + action);}
//        }
//    }

    public void addToQueue(ParsedDTO dto){

    }
}
