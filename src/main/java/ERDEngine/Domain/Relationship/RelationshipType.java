package ERDEngine.Domain.Relationship;

import ERDEngine.Domain.Attribute;
import ERDEngine.Domain.SchemaElement;
import common.type.Cardinality;

import java.util.*;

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
            return;
        }
        throw new IllegalArgumentException("Can't update mapping type");
    }

    public void addAttribute(Attribute attr){
        if (isNameDuplicate(attr.getName())){
            throw new IllegalArgumentException("Duplicate attribute name");
        }

        attributes.add(attr);
    }

    public void deleteAttribute(UUID attrId){
        Attribute attr = getAttribute(attrId);
        if (attr == null) {
            throw new IllegalArgumentException("attribute not found");
        }

        attributes.remove(attr);
    }

    private Attribute getAttribute(UUID attrId){
        for (int i = 0; i < attributes.size(); i++){
            Attribute attr = attributes.get(i);
            if (attr.getId().equals(attrId)){}
                return attr;
        }
        return null;
    }

    public List<Attribute> getAllAttributes() {
        return attributes;
    }

    public void setParticipants(List<RelationshipParticipant> dominators,
                                RelationshipParticipant dominant) {
        this.dominators = new ArrayList<>(dominators); // 방어적 복사
        this.dominant = dominant;

        // 모든 데이터 세팅이 끝난 후 단 한 번만 호출
        updateMappingType();
    }

    public List<RelationshipParticipant> getDominators(){
        return dominators;
    }

    public RelationshipParticipant getDominant(){
        return dominant;
    }

    public RelationMappingType getMappingType() {
        return mappingType;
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

    public Set<UUID> getAllParticipantsId(){
        Set<UUID> ids = new HashSet<>();
        dominators.forEach(d -> ids.add(d.getEntity().getId()));
        if (dominant != null) ids.add(dominant.getEntity().getId());
        return ids;
    }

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
