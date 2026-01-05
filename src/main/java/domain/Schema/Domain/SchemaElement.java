package domain.Schema.Domain;

import java.util.UUID;

public abstract class SchemaElement {

    protected final String id;
    protected String name;

    public SchemaElement(String name) {
        this.id = UUID.randomUUID().toString();
        this.name = name;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
