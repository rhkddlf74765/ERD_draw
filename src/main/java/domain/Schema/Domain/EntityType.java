package domain.Schema.Domain;

import domain.Schema.Domain.Constraints.ConstraintType;
import domain.Schema.Domain.Relationship.RelationshipType;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class EntityType extends SchemaElement {

    private final List<Attribute> attributes = new ArrayList<>();
    private final List<Attribute> primaryKeyCache = new ArrayList<>();

    private Set<RelationshipType> relationships = new HashSet<>();


    public EntityType(String name) {
        super(name);
    }

    /*
        Attribute를 추가한다.
        Attribute가 PK일 경우, EntityType이 관리하는 pk cache에 추가한다.
     */
    public void addAttribute(Attribute attr){
        if (attr.hasConstraint(ConstraintType.PRIMARY_KEY)){
            if (primaryKeyCache.contains(attr)){
                throw new IllegalArgumentException("Primary key already exists");
            }
            primaryKeyCache.add(attr);
        }

        if (getAttribute(attr.getName()) != null){
            throw new IllegalArgumentException("Duplicate attribute name");
        }

        attributes.add(attr);
    }

    public void deleteAttribute(String attrId){
        Attribute attr = getAttribute(attrId);
        if (attr == null) {
            throw new IllegalArgumentException("attribute not found");
        }

        if (primaryKeyCache.contains(attr)) {
            primaryKeyCache.remove(attr);
        }

        attributes.remove(attr);
    }

    public Attribute getAttribute(String attrId){
        for (int i = 0; i < attributes.size(); i++){
            Attribute attr = attributes.get(i);
            if (attr.getName().equals(attrId))
                return attr;
        }
        return null;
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

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("EntityType [name=" + name + ", attributes=" + attributes + ", relationships=" + relationships + "]");
        return sb.toString();
    }

}
