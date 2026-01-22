package Transformer;

import ERDEngine.Domain.Attribute;
import ERDEngine.Domain.Constraints.Constraint;
import ERDEngine.Domain.EntityType;
import ERDEngine.Domain.Relationship.RelationMappingType;
import ERDEngine.Domain.Relationship.RelationshipType;
import ERDEngine.Domain.SchemaElement;
import ERDEngine.Repository.SchemaElementRepository;
import application.dto.transformSourceDTO.relationalSourceDTO.*;
import application.dto.transformSourceDTO.relationalSourceDTO.constraintDTO.ConstraintDTO;
import common.ConstraintFactory;
import relationalModel.Column;
import relationalModel.RelationalRepository;
import relationalModel.RelationalService;
import relationalModel.Table;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class EtoRTransformer implements Transformer <RelationalSourceDTO,RelationalRepository> {
    private final RelationalService service;

    public EtoRTransformer(RelationalService service) {
        this.service = service;
    }

    @Override
    public RelationalRepository transform(RelationalSourceDTO dto) {
        if (dto instanceof EntitySourceDTO){
            handleEntity((EntitySourceDTO) dto);
        }
        else if (dto instanceof AttributeSourceDTO){
            handleAttribute((AttributeSourceDTO) dto);
        }
        else {
            handleRelationship((RelationshipSourceDTO) dto);
        }
        return service.getRepository();
    }

    public void handleEntity(EntitySourceDTO dto) {
        switch (dto.getAction()){
            case ADD -> service.createTable(dto.getName(), dto.getId());
            case UPDATE -> {

            }
            case DELETE -> service.deleteTable(dto.getId());
        }
    }
    public void handleAttribute(AttributeSourceDTO dto) {
        switch (dto.getAction()){
            case ADD -> {
                Column col = service.createColumn(dto.getName(), dto.getType(), dto.getId());
                for (ConstraintDTO conDTO : dto.getConstraints()){
                    Constraint con = handleConstraint(conDTO);
                    service.addConstraintToColumn(con, col);
                }
                service.addColumnToTable(dto.getEntityId(), col);
            }
            case UPDATE -> {

            }
            case DELETE -> service.deleteColumnToTable(dto.getEntityId(), dto.getId());
        }
    }
    public Constraint handleConstraint(ConstraintDTO dto) {
        return ConstraintFactory.createConstraint(dto.getType(), dto.getValue());
    }
    public void handleRelationship(RelationshipSourceDTO dto) {
        switch (dto.getAction()){
            case ADD -> {
                RelationMappingType type = dto.getType();
                if (type.isNeedsJuctionTable()){
                    Table juctionTable = service.createJunctionTable(dto.getName());

                    List<UUID> parentIds = new ArrayList<>();
                    dto.getDominants().forEach(pto -> parentIds.add(pto.getId()));
                    parentIds.add(dto.getSubordinate().getId());

                    service.relationshipMapping(parentIds, juctionTable.getId(), type);
                }
                else {
                    List<UUID> parentIds = new ArrayList<>();
                    dto.getDominants().forEach(pto -> parentIds.add(pto.getId()));
                    service.relationshipMapping(parentIds, dto.getSubordinate().getId(), type);
                }
            }
            case UPDATE ->{

            }
            case DELETE -> {
                RelationMappingType type = dto.getType();
                List<UUID> parentIds = new ArrayList<>();
                UUID subordinateId = dto.getSubordinate().getId();
                dto.getDominants().forEach(pto -> parentIds.add(pto.getId()));

                if (type.isNeedsJuctionTable()) {
                    // 1. 교차 테이블 모델인 경우: 교차 테이블 자체를 삭제 (또는 관계 컬럼 제거)
                    // Junction Table의 ID를 DTO가 들고 있어야 정확한 삭제가 가능합니다.
                    subordinateId = service.getTableByName(dto.getName()).getId();
                    service.deleteTable(subordinateId);

                    // 2. 참조 맵 해제: 부모들 -> 교차 테이블, 자식 -> 교차 테이블 간의 연결 해제
                    parentIds.add(dto.getSubordinate().getId());
                } else {
                    // 3. 일반 FK 모델인 경우: Subordinate 테이블에서 생성된 FK 컬럼 제거
                    // 주의: 생성 시 사용했던 FK ID들을 추적하거나 명명 규칙으로 찾아야 합니다.
                    service.removeRelationship(parentIds, dto.getSubordinate().getId(), type);
                }
                // 4. 참조 맵 해제
                for (UUID pId : parentIds) {
                    service.getRepository().removeReference(pId, subordinateId);
                }
            }
        }
    }

}
