package com.example.ERD_generator.diagram;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.util.ArrayList;
import java.util.List;

@Converter
public class DiagramNodeListConverter implements AttributeConverter<List<DiagramNode>, String> {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final TypeReference<List<DiagramNode>> TYPE = new TypeReference<>() {
    };

    @Override
    public String convertToDatabaseColumn(List<DiagramNode> attribute) {
        try {
            return OBJECT_MAPPER.writeValueAsString(attribute == null ? List.of() : attribute);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("failed to serialize diagram nodes", exception);
        }
    }

    @Override
    public List<DiagramNode> convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isBlank()) {
            return new ArrayList<>();
        }

        try {
            return new ArrayList<>(OBJECT_MAPPER.readValue(dbData, TYPE));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("failed to deserialize diagram nodes", exception);
        }
    }
}
