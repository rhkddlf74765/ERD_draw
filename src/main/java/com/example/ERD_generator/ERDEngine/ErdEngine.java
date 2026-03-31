package com.example.ERD_generator.ERDEngine;

import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.attribute.AttributeKind;
import com.example.ERD_generator.ERDEngine.Repository.SchemaElementRepository;
import com.example.ERD_generator.ERDEngine.service.AttributeService;
import com.example.ERD_generator.ERDEngine.service.EntityTypeService;
import com.example.ERD_generator.ERDEngine.service.RelationshipService;
import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import com.example.ERD_generator.applicationLayer.QueryLineResolver;
import com.example.ERD_generator.ERDEngine.Domain.Constraints.Constraint;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipParticipant;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.*;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.parsedConstraintDTO.ParsedConstraintDTO;
import com.example.ERD_generator.common.ConstraintFactory;
import com.example.ERD_generator.common.type.AttributeType;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;


import java.util.List;

@Component
@RequiredArgsConstructor
public class ErdEngine {

    private final EntityTypeService entityTypeService;
    private final AttributeService attributeService;
    private final RelationshipService relationshipService;
    private final SchemaElementRepository schemaElementRepository;
    private final QueryLineResolver resolver;


    /**
     * 새로운 entry를 생성하고 DB에 저장한다. (auto-increment)
     * @param dto: 파싱된 dto
     * @return 생성된 {@link SchemaElement}
     * @throws IllegalArgumentException: 잘못된 엔트리 타입
     */
    @Transactional
    public SchemaElement add(ParsedDTO dto){

        SchemaElement element;
        EntryType entryType = dto.getEntryType();

        switch(entryType){
            case ENTITY -> element = addEntity((ParsedEntityDTO) dto);
            case RELATIONSHIP -> element = addRelationship((ParsedRelationshipDTO) dto);
            case ATTRIBUTE -> element = addAttribute((ParsedAttributeDTO) dto);
            default -> throw new IllegalArgumentException("Invalid EntryType: "+dto.getEntryType());
        }

        System.out.println("DEBUG: elementId : "+element.getId());

        resolver.save(element.getId(), entryType);

        return element;
    }

    /**
     * 이전에 입력했던 줄에서 생성한 객체를 새로 받은 dto로 생성되는 객체로 교체한다.
     * @param dto: 파싱된 dto
     * @param lineNum: 변경하고자 하는 입력 줄
     * @throws IllegalArgumentException: 변경하고자 하는 엔트리의 타입이 전달된 dto의 타입과 다를 경우
     */
    @Transactional
    public void update(ParsedDTO dto, int lineNum){

        // get Entry by line number
        Long existingId = resolver.resolve(lineNum);
        SchemaElement existing = getEntry(existingId);

        // type checking
        // 변경하고자 하는 엔트리의 타입이 전달된 dto가 가리키는 타입과 다를 경우 오류 발생
        EntryType dtoType = dto.getEntryType();
        if (!existing.getEntryType().equals(dtoType)){
            throw new IllegalArgumentException("Type mismatch");
        }

        // service 계층을 호출하여 update 로직 실행

        switch (existing.getEntryType()){
            // Entity는 단순히 이름을 변경한다.
            case ENTITY -> entityTypeService.updateEntityTypeName(existingId, ((ParsedEntityDTO) dto).getName());

            // Relationship의 경우 데이터 무결성을 위해 삭제한 후 새롭게 생성한다.
            case RELATIONSHIP -> {
                // delete and create
                relationshipService.deleteRelationship(existingId);


                RelationshipType rel = addRelationship((ParsedRelationshipDTO) dto);

                resolver.updateMapping(lineNum, rel.getId());
            }

            // attribute의 경우
            case ATTRIBUTE -> {

                // get existing parent
                // this is the new parent
                Long newParentId = getActiveParentId(lineNum);
                SchemaElement newParent = getEntry(newParentId);

                // create constraints
                List<Constraint> constraints = ((ParsedAttributeDTO) dto).getConstraints().stream()
                        .map(this::createConstraint)
                        .toList();

                // change the field values
//                attributeService.updateAttribute(existingId, newParent,
//                        ((ParsedAttributeDTO) dto).getName(), ((ParsedAttributeDTO) dto).getAttributeType(), constraints);
            }
        }
    }

    public SchemaElement getEntry(Long entryId) {
        return schemaElementRepository.findById(entryId)
                .orElseThrow(() -> new IllegalArgumentException("Invalid EntryId: "+entryId));
    }

    @Transactional
    public SchemaElement delete(int lineNum){

        // get Entry
        Long prevEntryId = resolver.resolve(lineNum);
        SchemaElement prevEntry = getEntry(prevEntryId);

        if (prevEntry instanceof EntityType){
            entityTypeService.deleteEntityType(prevEntryId);
        }
        else if (prevEntry instanceof Attribute){
            attributeService.deleteAttribute(prevEntryId);
        }
        else if (prevEntry instanceof RelationshipType){
            relationshipService.deleteRelationship(prevEntryId);
        }
        else {
            throw new IllegalArgumentException("[delete] Invalid EntryType: " + prevEntry);
        }

        resolver.delete(lineNum);
        return prevEntry;
    }

    private EntityType addEntity(ParsedEntityDTO dto){
        return entityTypeService.createEntityType(dto.getName());
    }

    private RelationshipType addRelationship(ParsedRelationshipDTO dto){
        List<RelationshipParticipant> participants = dto.getParticipantDTOS().stream()
                .map(this::createParticipant)
                .toList();

        return relationshipService.createRelationship(dto.getName(), participants);
    }

    public SchemaElement getParentForAttribute(Long attributeId){
        return attributeService.getParent(attributeId);
    }

    public RelationshipParticipant createParticipant(ParsedParticipantDTO dto) {

        // check if ParticipantDTO is pointing EntityType
        String entityName = dto.getEntityName();
        EntityType entity = entityTypeService.getEntityByName(entityName);

        return new RelationshipParticipant(
                dto.getCardi(),
                entity,
                dto.getParticipation()
        );

    }

    /**
     * 파서로부터 생성된 dto의 데이터를 이용하여 {@link Attribute} 객체를 생성한다.
     * @param dto
     * @return
     */
    @Transactional
    protected Attribute addAttribute(ParsedAttributeDTO dto){

        // resolve parent
        Long parentId = getActiveParentId(dto.getLineNumber());
        SchemaElement parent = getEntry(parentId);

        // attribute 종류 확인
        AttributeKind kind = dto.getAttributeKind();

        Attribute newAttr;

        // Composite Attribute로 단독으로 선언됐을 경우
        // 속성을 만들고 부모와 연결해준 후 제약조건 부여 없이 바로 반환한다.
        if (kind == AttributeKind.COMPOSITE) {
            // Composite attribute의 이름
            newAttr = attributeService.createCompositeAttribute(dto.getName());
            attributeService.injectAttributeToParent(parent, newAttr);
            return newAttr;
        }

        boolean needparentAttribute = (dto.getChildName() != null);

        String attrName = needparentAttribute ? dto.getChildName() : dto.getName();

        // create constraints
        List<Constraint> constraints = dto.getConstraints().stream()
                .map(this::createConstraint)
                .toList();

        // Composite가 아닌 종류의 Attribute 객체 생성
        newAttr = createNonCompositeAttribute(attrName, dto.getAttributeType(), kind);

        // 속성 객체에 제약 조건 주입
        attributeService.injectConstraintsToAttribute(newAttr, constraints);

        // Composite 속성의 자식으로 설정한다.
        // 분기 조건 설정
        // DOT 토큰을 이용해서 Composite Attribute의 자식으로 설정되는 속성일 경우
        if (needparentAttribute) {
            // Composite 속성이 있는지 확인하고 없으면 새로 생성한다. (바로 위의 로직과 일치하므로 헬퍼 함수를 생성한다.)
            Attribute comp = attributeService.getAttributeFromParentByName(dto.getName(), parent);

            if (comp == null) {
                comp = attributeService.createCompositeAttribute(dto.getName());
            }

            attributeService.addChildAttributeToComposite(comp, newAttr);

            attributeService.injectAttributeToParent(parent, comp);

            // 자식 속성이 저장된 Composite Attribute로 반환된다.
            return comp;
        }

        // 부모 SchemaElement에 attribute 추가
        attributeService.injectAttributeToParent(parent, newAttr);

        // return new attribute object
        return attributeService.save(newAttr);
    }

    /**
     * Multivalued, Singlevalue Attribute 객체를 생성하여 반환한다.
     * @param attrName 속성 이름
     * @param attributeType 속성의 데이터 타입
     * @param kind 속성 종류 {@link AttributeKind}
     * @return 생성된 {@link Attribute} 객체
     * @throws IllegalArgumentException
     */
    private Attribute createNonCompositeAttribute(String attrName, AttributeType attributeType, AttributeKind kind) {

        Attribute newAttr;

        if (kind == AttributeKind.MULTIVALUED) {
            newAttr = attributeService.createMultiAttribute(attrName, attributeType);
        }
        else if (kind == AttributeKind.SINGLEVALUED) {
            newAttr = attributeService.createSingleAttribute(attrName, attributeType);
        }
        else {
            throw new IllegalArgumentException("알 수 없는 attributeKind: "+kind);
        }

        return newAttr;
    }

    /**
     * Constraint 객체를 factory pattern으로 생성
     * @param dto
     * @return
     * @throws IllegalArgumentException
     */
    private Constraint createConstraint(ParsedConstraintDTO dto){
        return ConstraintFactory.createConstraint(dto.getType(), dto.getValues());
    }

    private EntryType getDtoTargetType(ParsedDTO dto){
        if (dto instanceof ParsedEntityDTO){
            return EntryType.ENTITY;
        }
        else if (dto instanceof ParsedRelationshipDTO){
            return EntryType.RELATIONSHIP;
        }
        else if (dto instanceof ParsedAttributeDTO){
            return EntryType.ATTRIBUTE;
        }

        throw new IllegalArgumentException("[getDtoTargetType] Invalid EntryType: " + dto.getEntryType());
    }

    private Long getActiveParentId(int attrLineNum){
        return resolver.getParentIdByCurrentAttributeLine(attrLineNum);
    }
}
