//package Transformer;
//
//import ERDEngine.Domain.Attribute;
//import ERDEngine.Domain.EntityType;
//import ERDEngine.Domain.Relationship.RelationshipType;
//import ERDEngine.Repository.SchemaElementRepository;
//import ERDEngine.Service.SchemaService;
//import relationalModel.Column;
//import relationalModel.RelationalRepository;
//import relationalModel.RelationalService;
//
//public class MappingCoordinator {
//    private final SchemaService schemaService;
//    private final SchemaElementRepository schemaRepo;
//    private final RelationalService relationalService;
//
//    public MappingCoordinator(SchemaService schemaService, SchemaElementRepository repo, RelationalService relationalService) {
//        this.schemaService = schemaService;
//        schemaRepo = repo;
//        this.relationalService = relationalService;
//    }
//
//    public void mappingAll(){
//        schemaRepo.getAllElements().forEach(e -> {
//            if (e instanceof EntityType){
//                relationalService.createTable((EntityType) e);
//            }
//            else {
//                mappingRelationship((RelationshipType) e);
//            }
//        });
//    }
//
//    private void mappingRelationship(RelationshipType r){
//        // M : N or N_Ary
//        if (r.getMappingType().isNeedsJuctionTable()){
//            relationalService.createJuctionTable(r.getName());
//
//        }
//        // 1 : 1 or 1 : N
//        else {
//
//        }
//    }
//}
