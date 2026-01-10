package ERDEngine.Factory;

import ERDEngine.Domain.EntityType;
import ERDEngine.Domain.Relationship.RelationshipType;
import ERDEngine.Domain.SchemaElement;

public class SchemaElementFactory {
    public static SchemaElement createSchemaElement(String type, String name) {
        return switch (type.toUpperCase()){
            case "ENTITY" -> new EntityType(name);
            case "RELATIONSHIP" -> new RelationshipType(name);
            default -> throw new IllegalArgumentException("unknown type : "+type);
        };
    }
}
