package com.example.ERD_generator.ERDEngine.Domain;

import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import jakarta.persistence.*;

@Entity
@Table(name="schema_element")
@Inheritance(strategy = InheritanceType.JOINED)
public abstract class SchemaElement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    protected Long id;

    @Column(name="name", nullable = false, unique = true)
    protected String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "entry_type", insertable = false, updatable = false, nullable = false)
    protected EntryType entryType;

    @Column(name = "user_id", nullable = false)
    protected Long userId;

    public SchemaElement() {}

    public SchemaElement(String name, EntryType entryType, Long userId)
    {
        this.name = name;
        this.entryType = entryType;
        this.userId = userId;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public EntryType getEntryType() {
        return entryType;
    }

    public void setEntryType(EntryType entryType) {
        this.entryType = entryType;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }
}