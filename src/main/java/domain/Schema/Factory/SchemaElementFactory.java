package domain.Schema.Factory;

import domain.Schema.Domain.EntityType;
import domain.Schema.Domain.Relationship.RelationshipType;
import domain.Schema.Domain.SchemaElement;

public class SchemaElementFactory {
    public static SchemaElement createSchemaElement(String type, String name) {
        return switch (type.toUpperCase()){
            case "ENTITY" -> new EntityType(name);
            case "RELATIONSHIP" -> new RelationshipType(name);
            default -> throw new IllegalArgumentException("unknown type : "+type);
        };
    }
}
