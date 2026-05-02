package com.example.ERD_generator.diagram;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.util.ArrayList;
import java.util.List;

@Converter
public class DiagramEdgeListConverter implements AttributeConverter<List<DiagramEdge>, String> {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final TypeReference<List<DiagramEdge>> TYPE = new TypeReference<>() {
    };

    @Override
    public String convertToDatabaseColumn(List<DiagramEdge> attribute) {
        try {
            return OBJECT_MAPPER.writeValueAsString(attribute == null ? List.of() : attribute);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("failed to serialize diagram edges", exception);
        }
    }

    @Override
    public List<DiagramEdge> convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isBlank()) {
            return new ArrayList<>();
        }

        try {
            return new ArrayList<>(OBJECT_MAPPER.readValue(dbData, TYPE));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("failed to deserialize diagram edges", exception);
        }
    }
}
