package com.example.ERD_generator.ERDEngine.Domain;

import java.util.UUID;


public abstract class SchemaElement {

    protected final UUID id;
    protected String name;

    public SchemaElement(String name) {
        this.id = UUID.randomUUID();
        this.name = name;
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
