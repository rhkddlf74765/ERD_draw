package com.example.ERD_generator.application.Transformer;

import com.example.ERD_generator.ERDEngine.Domain.Constraints.Constraint;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationMappingType;
import com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.AttributeExportDTO;
import com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.EntityExportDTO;
import com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.RelationshipExportDTO;
import com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.SchemaExportDTO;
import com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.constraintDTO.ConstraintExportDTO;
import com.example.ERD_generator.common.ConstraintFactory;
import com.example.ERD_generator.common.type.Participation;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import org.springframework.stereotype.Component;
import com.example.ERD_generator.relationalModel.domain.SchemaColumn;
import com.example.ERD_generator.relationalModel.repository.RelationalRepository;
import com.example.ERD_generator.relationalModel.service.RelationalService;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Component
public class EtoRTransformer implements Transformer <SchemaExportDTO,RelationalRepository> {
    private final RelationalService service;

    public EtoRTransformer(RelationalService service) {
        this.service = service;
    }

    @Override
    public RelationalRepository transform(SchemaExportDTO dto) {
        if (dto instanceof EntityExportDTO){
            handleEntity((EntityExportDTO) dto);
        }
        else if (dto instanceof AttributeExportDTO){
            handleAttribute((AttributeExportDTO) dto);
        }
        else {
            handleRelationship((RelationshipExportDTO) dto);
        }
        return service.getRepository();
    }

    private void handleEntity(EntityExportDTO dto) {
        switch (dto.getAction()){
            case ADD -> createTable(dto);
            case UPDATE -> updateTable(dto);
            case DELETE -> deleteTable(dto.getId());
        }
    }

    private void createTable(EntityExportDTO dto){
        service.createTable(dto.getName());
    }

    private void updateTable(EntityExportDTO dto){

    }

    private void deleteTable(String tableName){
        service.deleteTableByName(tableName);
    }

    private void handleAttribute(AttributeExportDTO dto) {
        switch (dto.getAction()){
            case ADD -> createColumn(dto);
            case UPDATE -> updateColumn(dto);
            case DELETE -> deleteColumn(dto.getId());
        }
    }

    private void createColumn(AttributeExportDTO dto) {
        SchemaColumn col = service.createColumn(dto.getName(), dto.getType());
        for (ConstraintExportDTO conDTO : dto.getConstraints()){
            Constraint con = handleConstraint(conDTO);
            service.addConstraintToColumn(con, col);
        }
        service.addColumnToTable(dto.getParentId(), col);
    }

    private void updateColumn(AttributeExportDTO dto) {

    }

    private void deleteColumn(UUID colId){
        service.deleteColumn(colId);
    }

    private Constraint handleConstraint(ConstraintExportDTO dto) {
        return ConstraintFactory.createConstraint(dto.getType(), dto.getValue());
    }

    private void handleRelationship(RelationshipExportDTO dto) {
        switch (dto.getAction()){
            case ADD -> createRelationship(dto);
            case UPDATE -> updateRelationship(dto);
            case DELETE -> deleteRelationship(dto);
        }
    }

    private void createRelationship(RelationshipExportDTO dto) {
        RelationMappingType type = dto.getType();
        if (type.isNeedsJuctionTable()){
            // 새롭게 생성되는 테이블의 id는 관계 id를 그대로 이용
            SchemaTable juctionSchemaTable = service.createJunctionTable(dto.getName(), dto.getId());

            List<UUID> parentIds = new ArrayList<>();
            dto.getDominants().forEach(pto -> parentIds.add(pto.getId()));
            parentIds.add(dto.getSubordinate().getId());

            service.relationshipMapping(parentIds, juctionSchemaTable.getId(), type, dto.getSubordinate().getParti()== Participation.TOTAL);
        }
        else {
            List<UUID> parentIds = new ArrayList<>();
            dto.getDominants().forEach(pto -> parentIds.add(pto.getId()));
            service.relationshipMapping(parentIds, dto.getSubordinate().getId(), type, dto.getSubordinate().getParti()== Participation.TOTAL);
        }

        dto.getAttributes().forEach(this::handleAttribute);
    }

    private void updateRelationship(RelationshipExportDTO dto) {

    }

    private void deleteRelationship(RelationshipExportDTO dto){
        RelationMappingType type = dto.getType();

        List<UUID> parentIds = new ArrayList<>();
        dto.getDominants().forEach(pto -> parentIds.add(pto.getId()));

        UUID fkTableId = dto.getSubordinate().getId();

        // 관계에 포함되어 있던 속성 삭제
        dto.getAttributes().forEach(this::handleAttribute);

        if (type.isNeedsJuctionTable()) {
            // 1. 교차 테이블 모델인 경우: 교차 테이블 자체를 삭제
            fkTableId = dto.getId();
            service.deleteTable(fkTableId);

            // 2. 관계에 참여하는 모든 테입블 엔티티 추가
            parentIds.add(dto.getSubordinate().getId());
        } else {
            // 3. 일반 FK 모델인 경우: Subordinate 테이블에서 생성된 FK 컬럼 제거
            // 주의: 생성 시 사용했던 FK ID들을 추적하거나 명명 규칙으로 찾아야 합니다.
            service.removeRelationship(parentIds, fkTableId, type);
        }
        // 4. 참조 맵 해제
        for (UUID pId : parentIds) {
            service.getRepository().removeReference(pId, fkTableId);
        }
    }

}
