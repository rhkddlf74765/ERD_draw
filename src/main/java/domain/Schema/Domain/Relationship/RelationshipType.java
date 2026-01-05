package domain.Schema.Domain.Relationship;

import domain.Schema.Domain.Attribute;
import domain.Schema.Domain.SchemaElement;

import java.util.ArrayList;
import java.util.List;

public class RelationshipType extends SchemaElement {

//    private Set<RelationshipParticipant> participants;

    private RelationshipParticipant dominator;
    private RelationshipParticipant dominant;

    private List<Attribute> attributes;


    public RelationshipType(String name){
        super(name);
        attributes = new ArrayList<>();
    }

    public void addAttribute(Attribute attr){
        attributes.add(attr);
    }

    public void deleteAttribute(Attribute attr){
        for (int i = 0; i < attributes.size(); i++){
            if (attributes.get(i).equals(attr)){
                attributes.remove(i);
                return;
            }
        }
        throw new IllegalArgumentException("attribute not found");
    }

    private Attribute getAttribute(String attrId){
        for (int i = 0; i < attributes.size(); i++){
            Attribute attr = attributes.get(i);
            if (attr.getId().equals(attrId)){}
                return attr;
        }
        return null;
    }

    public List<Attribute> getAttributes() {
        return attributes;
    }

    public void setAttributes(List<Attribute> attributes) {
        this.attributes = attributes;
    }

    public void setDominator(RelationshipParticipant participant){
        dominator = participant;
    }

    public RelationshipParticipant getDominator(){
        return dominator;
    }

    public void setDominant(RelationshipParticipant participant){
        dominant = participant;
    }

    public RelationshipParticipant getDominant(){
        return dominant;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("RelationshipType [name=");
        sb.append(name);
        sb.append(", dominator=");
        sb.append(dominator);
        sb.append(", dominant=");
        sb.append(dominant);
        sb.append(", attributes=");
        sb.append(attributes);
        sb.append("]");
        return sb.toString();
    }
}
