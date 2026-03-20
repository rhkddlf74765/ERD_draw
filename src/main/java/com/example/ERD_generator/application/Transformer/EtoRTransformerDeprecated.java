package com.example.ERD_generator.application.Transformer;

import com.example.ERD_generator.ERDEngine.Domain.Constraints.Constraint;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.application.Transformer.erd2rel.RelationalMappingBlueprint;
import com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.attributeExportDTO.AttributeExportDTO;
import com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.EntityExportDTO;
import com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.RelationshipExportDTO;
import com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.SchemaExportDTO;
import com.example.ERD_generator.application.dto.transformDTO.schemaExportDTO.constraintDTO.ConstraintExportDTO;
import com.example.ERD_generator.common.ConstraintFactory;
import com.example.ERD_generator.relationalModel.repository.SchemaColumnRepository;
import com.example.ERD_generator.security.SecurityUtil;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Component;
import com.example.ERD_generator.relationalModel.domain.SchemaColumn;
import com.example.ERD_generator.relationalModel.service.RelationalService;
//
//@Component
//public class EtoRTransformerDeprecated implements Transformer <SchemaElement, RelationalMappingBlueprint> {
//    private final RelationalService service;
//    private final SchemaColumnRepository columnRepository;
//
//    public EtoRTransformerDeprecated(RelationalService service, SchemaColumnRepository columnRepository) {
//        this.service = service;
//        this.columnRepository = columnRepository;
//    }
//
//    @Override
//    public RelationalMappingBlueprint transform(SchemaExportDTO dto) {
//        if (dto instanceof EntityExportDTO){
//            handleEntity((EntityExportDTO) dto);
//        }
//        else if (dto instanceof AttributeExportDTO){
//            handleAttribute((AttributeExportDTO) dto);
//        }
//        else {
//            handleRelationship((RelationshipExportDTO) dto);
//        }
//    }
//
//    private void handleEntity(EntityExportDTO dto) {
//        switch (dto.getAction()){
//            case ADD -> createTable(dto);
//            case UPDATE -> updateTable(dto);
//            case DELETE -> deleteTable(dto.getId());
//        }
//    }
//
//    private void createTable(EntityExportDTO dto){
//        service.createTable(dto.getName());
//    }
//
//    private void updateTable(EntityExportDTO dto){
//
//    }
//
//    private void deleteTable(Long tableId){
//        service.deleteTable(tableId);
//    }
//
//    private void handleAttribute(AttributeExportDTO dto) {
//        switch (dto.getAction()){
//            case ADD -> createColumn(dto);
//            case UPDATE -> updateColumn(dto);
//            case DELETE -> deleteColumn(dto.getId());
//        }
//    }
//
//    private void createColumn(AttributeExportDTO dto) {
//
//        // Composite일 경우 leaf까지 평탄화
//
//
//        // Multivalued일 경우 테이블 생성
//
//        SchemaColumn col = service.createColumn(dto.getName(), dto.getType());
//
//
//        // 컬럼에 제약조건 설정
//        for (ConstraintExportDTO conDTO : dto.getConstraints()){
//            Constraint con = handleConstraint(conDTO);
//            service.addConstraintToColumn(con, col);
//        }
//
//        // 컬럼을 테이블에 연결
//        service.addColumnToTable(dto.getRefSchemaId(), col);
//    }
//
//    private void updateColumn(AttributeExportDTO dto) {
//
//    }
//
//    /**
//     * 컬럼 ID만을 이용해 해당 컬럼을 삭제한다.
//     * @param colId: 삭제할 컬럼의 ID
//     * @throws IllegalArgumentException {@link #getColumn(Long)}: 컬럼이 존재하지 않음
//     */
//    @Transactional
//    protected void deleteColumn(Long colId){
//        columnRepository.deleteById(colId);
//    }
//
//    /**
//     * Constraint 객체를 생성하여 반환한다.
//     * @param dto: 제약 조건 정보가 담긴 객체
//     * @return 생성된 {@link Constraint} 객체
//     */
//    private Constraint handleConstraint(ConstraintExportDTO dto) {
//        return ConstraintFactory.createConstraint(dto.getType(), dto.getValue());
//    }
//
//    /**
//     * relational model에 관계에 대한 생성/수정/삭제 로직을 수행한다.
//     * @param dto: 관계 정보가 담긴 객체
//     */
//    private void handleRelationship(RelationshipExportDTO dto) {
//        switch (dto.getAction()){
//            case ADD -> createRelationship(dto);
//            case UPDATE -> updateRelationship(dto);
//            case DELETE -> deleteRelationship(dto);
//        }
//    }
//
//    /**
//     * 관계를 relational model에 매핑한다.
//     * @param dto: 관계 정보가 담긴 객체
//     */
//    private void createRelationship(RelationshipExportDTO dto) {
////        RelationMappingType type = dto.getType();
////        if (type.isNeedsJuctionTable()){
////            // M : N, N_Ary 관계를 매핑하기 위해 새로운 테이블을 생성한다.
////            SchemaTable juctionSchemaTable = service.createJunctionTable(dto.getName());
////
////            // M : N과 N_ary 관계에서는 관련된 모든 entity들이 dominant로 참여한다.
////            List<Long> parentIds = new ArrayList<>();
////            dto.getDominants().forEach(pto -> parentIds.add(pto.getId()));
////
////            // 관계 테이블에 생성되는 FK는 기본적으로 NOT NULL을 가진다.
////            service.relationshipMapping(parentIds, juctionSchemaTable.getId(), type, true);
////        }
////        else {
////            List<UUID> parentIds = new ArrayList<>();
////            dto.getDominants().forEach(pto -> parentIds.add(pto.getId()));
////            service.relationshipMapping(parentIds, dto.getSubordinate().getId(), type, dto.getSubordinate().getParti()== Participation.TOTAL);
////        }
////
////        dto.getAttributes().forEach(this::handleAttribute);
//    }
//
//    private void updateRelationship(RelationshipExportDTO dto) {
//
//    }
//
//    private void deleteRelationship(RelationshipExportDTO dto){
////        RelationMappingType type = dto.getType();
////
////        List<UUID> parentIds = new ArrayList<>();
////        dto.getDominants().forEach(pto -> parentIds.add(pto.getId()));
////
////        UUID fkTableId = dto.getSubordinate().getId();
////
////        // 관계에 포함되어 있던 속성 삭제
////        dto.getAttributes().forEach(this::handleAttribute);
////
////        if (type.isNeedsJuctionTable()) {
////            // 1. 교차 테이블 모델인 경우: 교차 테이블 자체를 삭제
////            fkTableId = dto.getId();
////            service.deleteTable(fkTableId);
////
////            // 2. 관계에 참여하는 모든 테입블 엔티티 추가
////            parentIds.add(dto.getSubordinate().getId());
////        } else {
////            // 3. 일반 FK 모델인 경우: Subordinate 테이블에서 생성된 FK 컬럼 제거
////            // 주의: 생성 시 사용했던 FK ID들을 추적하거나 명명 규칙으로 찾아야 합니다.
////            service.removeRelationship(parentIds, fkTableId, type);
////        }
////        // 4. 참조 맵 해제
////        for (UUID pId : parentIds) {
////            service.getRepository().removeReference(pId, fkTableId);
////        }
//    }
//
//    private SchemaColumn getColumn(Long columnId) {
//
//        Long userId = SecurityUtil.getCurrentUserId();
//
//        return columnRepository.findById(columnId)
//                .orElseThrow(() -> new IllegalArgumentException("COLUMN NOT FOUND"));
//    }
//
//}
