package domain.Schema.Domain.Relationship;

import domain.Schema.Domain.Attribute;
import domain.Schema.Domain.SchemaElement;

import java.util.ArrayList;
import java.util.List;

public class RelationshipType extends SchemaElement {

    private RelationMappingType mappingType;

    private List<RelationshipParticipant> dominators = new ArrayList<>();
    private RelationshipParticipant dominant;

    private List<Attribute> attributes = new ArrayList<>();


    public RelationshipType(String name){
        super(name);
    }

    public void updateMappingType(){
        int totalParticipants = dominators.size() + (dominant != null ? 1 : 0);

        // N-ary
        if (totalParticipants > 2){
            mappingType = RelationMappingType.N_ARY;
            return;
        }

        if (totalParticipants == 2 && dominant != null && !dominators.isEmpty()){
            RelationshipParticipant dominator = dominators.get(0);

            boolean isDominatorMany = dominator.getCardinality() == Cardinality.MANY;
            boolean isDominantMany = dominant.getCardinality() == Cardinality.MANY;

            if (isDominatorMany && isDominantMany){
                mappingType = RelationMappingType.MANY_TO_MANY;
            }
            else if (isDominatorMany || isDominantMany){
                mappingType = RelationMappingType.ONE_TO_MANY;
            }
            else {
                mappingType = RelationMappingType.ONE_TO_ONE;
            }
        }
    }

    public boolean isValid(){
        int totalParticipants = dominators.size() + (dominant != null ? 1 : 0);
        return totalParticipants >= 2;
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

    public void addDominator(RelationshipParticipant participant){
        dominators.add(participant);
        updateMappingType();
    }

    public void deleteDominator(RelationshipParticipant participant){
        dominators.remove(participant);
        updateMappingType();
    }

    public List<RelationshipParticipant> getDominators(){
        return dominators;
    }

    public void setDominant(RelationshipParticipant participant){
        dominant = participant;
        updateMappingType();
    }

    public void deleteDominant(){
        dominant = null;
        updateMappingType();
    }

    public RelationshipParticipant getDominant(){
        return dominant;
    }

    public RelationMappingType getMappingType() {return mappingType;}


    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("RelationshipType [name=");
        sb.append(name);
        sb.append(", dominator=");
        sb.append(dominators);
        sb.append(", dominant=");
        sb.append(dominant);
        sb.append(", attributes=");
        sb.append(attributes);
        sb.append("]");
        return sb.toString();
    }
}
