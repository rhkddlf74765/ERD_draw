package com.example.ERD_generator.applicationLayer;

import com.example.ERD_generator.ERDEngine.Domain.Attribute;
import com.example.ERD_generator.ERDEngine.Domain.AttributeTransfer;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.ErdEngine;
import com.example.ERD_generator.ERDEngine.Repository.SchemaElementRepository;
import com.example.ERD_generator.application.Transformer.EtoRTransformer;
import com.example.ERD_generator.application.converter.SchemaDTOConverter;
import com.example.ERD_generator.application.dto.ParsedDTO.ParsedDTO;
import com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.SchemaExportDTO;
import org.springframework.stereotype.Service;

@Service
public class SchemaManager {
    private final ErdEngine erdEngine;
    private final SchemaElementRepository schemaElementRepository;
    private final SchemaDTOConverter schemaDTOConverter;
    private final EtoRTransformer etoRTransformer;

    public SchemaManager(ErdEngine erdEngine, SchemaElementRepository schemaElementRepository,SchemaDTOConverter schemaDTOConverter, EtoRTransformer etoRTransformer) {
        this.erdEngine = erdEngine;
        this.schemaElementRepository = schemaElementRepository;
        this.schemaDTOConverter = schemaDTOConverter;
        this.etoRTransformer = etoRTransformer;
    }

    public void executeInternalLogic(ParsedDTO parsedDTO) {
        SchemaElement schema = erdEngine.execute(parsedDTO);

        if (schema instanceof Attribute) {
            AttributeTransfer attrExportDTO = new AttributeTransfer((Attribute) schema, schemaElementRepository.getParentIdForAttribute(schema.getId()));
            schema = attrExportDTO;
        }
        SchemaExportDTO schemaDTO = schemaDTOConverter.convert(schema, parsedDTO.getAction());
        etoRTransformer.transform(schemaDTO);
    }

    public void addToQueue(ParsedDTO dto){

    }
}
