package com.example.ERD_generator.ERDEngine.Domain;

import com.example.ERD_generator.common.type.ConstraintType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;

import java.util.*;

public class EntityType extends SchemaElement {

    private final List<Attribute> attributes = new ArrayList<>();
    private final List<Attribute> primaryKeyCache = new ArrayList<>();

    private Set<RelationshipType> relationships = new HashSet<>();

    public EntityType(String name) {
        super(name);
    }

    public void addAttribute(Attribute attr){

        // check if attribute is already in Entity
        if (isNameDuplicate(attr.getName())){
            throw new IllegalArgumentException("Duplicate attribute name");
        }

        // check if it is PK
        if (attr.hasConstraint(ConstraintType.PRIMARY_KEY)){
            if (primaryKeyCache.contains(attr)){
                throw new IllegalArgumentException("Primary key already exists");
            }
            primaryKeyCache.add(attr);
        }

        attributes.add(attr);
    }

    public void deleteAttribute(UUID attrId){
        Attribute attr = getAttribute(attrId);
        if (attr == null) {
            throw new IllegalArgumentException("attribute not found");
        }

        if (primaryKeyCache.contains(attr)) {
            primaryKeyCache.remove(attr);
        }

        attributes.remove(attr);
    }

    public void addPkInCache(Attribute attr){
        if (primaryKeyCache.contains(attr)) throw new IllegalArgumentException("Primary key already exists");
        primaryKeyCache.add(attr);
    }

    public void deletePkInCache(Attribute attr){
        primaryKeyCache.remove(attr);
    }

    public Attribute getAttribute(UUID attrId){
        for (int i = 0; i < attributes.size(); i++){
            Attribute attr = attributes.get(i);
            if (attr.getId().equals(attrId))
                return attr;
        }
        return null;
    }

    private boolean isNameDuplicate(String attrName){
        for (int i = 0; i < attributes.size(); i++){
            Attribute attr = attributes.get(i);
            if (attr.getName().equals(attrName)){
                return true;
            }
        }
        return false;
    }

    public void addRelationship(RelationshipType rel){
        relationships.add(rel);
    }

    public void deleteRelationship(RelationshipType rel){
        relationships.remove(rel);
    }

    public void deleteAllRelationships(){
        relationships.clear();
    }

    public Set<RelationshipType> getRelationships(){
        return relationships;
    }

    public List<Attribute> getAttributes() {
        return attributes;
    }

    public List<Attribute> getPrimaryKeyCache() {return primaryKeyCache;}

    public boolean hasPrimaryKey() {return !primaryKeyCache.isEmpty();}
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("EntityType [name=" + name + ", attributes=" + attributes + ", relationships=" + relationships + "]");
        return sb.toString();
    }

}
