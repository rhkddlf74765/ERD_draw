package Transformer;

import ERDEngine.Domain.Attribute;
import ERDEngine.Domain.EntityType;
import ERDEngine.Domain.Relationship.RelationshipType;
import ERDEngine.Domain.SchemaElement;
import ERDEngine.Repository.SchemaElementRepository;
import relationalModel.RelationalRepository;

public class EtoRTransformer implements Transformer <RelationalRepository> {
    private final SchemaElementRepository ERDrepo;
    private final RelationalRepository relationalRepo;

    public EtoRTransformer(SchemaElementRepository ERDrepo, RelationalRepository relationalRepo) {
        this.ERDrepo = ERDrepo;
        this.relationalRepo = relationalRepo;
    }

    public void createTable(EntityType e) {

    }

    public void createColumn(Attribute a) {

    }

    public void mappingRelationship(RelationshipType r) {

    }

    @Override
    public RelationalRepository transform() {
        for (SchemaElement e : ERDrepo.getAllElements()){
            if (e instanceof EntityType){
                createTable((EntityType) e);
            }
            else if (e instanceof Attribute){
                createColumn( (Attribute) e);
            }
            else {
                mappingRelationship((RelationshipType) e);
            }
        }
    }
}
