package com.example.ERD_generator.ERDEngine.service;

import com.example.ERD_generator.ERDEngine.Domain.attribute.*;
import com.example.ERD_generator.ERDEngine.Domain.Constraints.Constraint;
import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.repository.AttributeRepository;
import com.example.ERD_generator.ERDEngine.repository.SchemaElementRepository;
import com.example.ERD_generator.common.type.AttributeType;
import com.example.ERD_generator.exception.schemaException.ParentNotFoundException;
import com.example.ERD_generator.exception.schemaException.AttributeNotFoundException;
import com.example.ERD_generator.security.SecurityUtil;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AttributeService {

    private final AttributeRepository attributeRepository;
    private final SchemaElementRepository schemaElementRepository;

    /**
     * Composite Attribute 객체를 생성 후 반환한다.
     * @param name
     * @return
     */
    public Attribute createCompositeAttribute(String name) {

        Long workspaceId = SecurityUtil.getCurrentWorkspaceId();

        return new CompositeAttribute(name, workspaceId);
    }

    /**
     * MultiValued Attribute 객체를 생성 후 반환한다.
     * @param name
     * @param type
     * @return
     */
    public Attribute createMultiAttribute(String name, AttributeType type) {

        Long workspaceId = SecurityUtil.getCurrentWorkspaceId();

        return new MultiAttribute(name, workspaceId, type);
    }

    /**
     * SingleValued Attribute 객체를 생성 후 반환한다.
     * @param name
     * @param type
     * @return
     */
    public Attribute createSingleAttribute(String name, AttributeType type) {

        Long workspaceId = SecurityUtil.getCurrentWorkspaceId();

        return new SingleAttribute(name, workspaceId, type);
    }

    /**
     * 생성된 {@link Attribute} 객체에 제약조건을 주입한다.
     * @param attr 제약 조건을 주입받을 {@link Attribute} 객체
     * @param constraints {@link List} 형태의 {@link Constraint}
     * @throws IllegalArgumentException 제약조건을 주입받고자 하는 속성의 종류가 {@link CompositeAttribute} 일 경우 발생
     */
    public void injectConstraintsToAttribute(Attribute attr ,List<Constraint> constraints){

        if (attr instanceof SingleAttribute single)
            single.setConstraints(constraints);
        else if (attr instanceof MultiAttribute multi)
            multi.setConstraints(constraints);
        else {
            throw new IllegalArgumentException("Constraints cannot be injected into an composite attribute");
        }
    }

    /**
     * Composite Attribute의 자식에 속성을 추가한다.
     * @param compositeAttr 생성된 {@link CompositeAttribute} 객체
     * @param childAttr 추가하고자 하는 생성된 {@link Attribute} 객체
     */
    public void addChildAttributeToComposite(Attribute compositeAttr, Attribute childAttr) {
        compositeAttr.addChild(childAttr);
    }

    /**
     * {@link SchemaElement} 부모 객체를 조회한 후 부모에서 속성을 제거한다.
     * <p>Cascading에 의해 속성을 삭제하면 연관된 제약 조건들이 삭제 되고 자식 속성들도 자동으로 삭제된다.</p>
     * @param attrId 제거하고자 하는 속성의 ID
     * @throws ParentNotFoundException 부모인 {@link SchemaElement}가 존재하지 않으면 발생 {@link #getParent(Long)}
     * @throws AttributeNotFoundException {@link Attribute} 객체가 존재하지 않으면 발생 {@link #getAttribute(Long)}
     */
    @Transactional
    public void deleteAttribute(Long attrId) {
        Attribute attr = getAttribute(attrId);
        Attribute deletionTarget = resolveDeletionTarget(attr);
        detachDeletionTarget(deletionTarget);
        attributeRepository.delete(deletionTarget);
    }

    /**
     * 생성된 속성 객체를 부모의 attributes 리스트에 추가해준다.
     * @param parent {@link SchemaElement} 부모 객체
     * @param attr 추가하고자 하는 {@link Attribute} 객체
     * @throws IllegalArgumentException 중복된 이름의 속성이 이미 존재하면 발생
     */
    @Transactional
    public void injectAttributeToParent(SchemaElement parent, Attribute attr) {
        if (parent instanceof EntityType entity){
            entity.addAttribute(attr);
        }
        else if (parent instanceof RelationshipType relationshipType){
            relationshipType.addAttribute(attr);
        }
    }

    /**
     * {@link SchemaElement} 부모 객체에서 해당 속성을 제거한다.
     * @param parent {@link SchemaElement} 부모 객체
     * @param attr 삭제하고자 하는 {@link Attribute} 객체
     * @throws IllegalArgumentException {@link Attribute}가 부모 {@link EntityType} 또는 {@link RelationshipType}의 리스트에 존재하지 않으면 발생
     */
    public boolean deleteAttributeFromParent(SchemaElement parent, Attribute attr) {
        if (parent instanceof EntityType entity){
            return entity.deleteAttribute(attr);
        }
        else if (parent instanceof RelationshipType relationshipType){
            return relationshipType.deleteAttribute(attr);
        }
        throw new IllegalArgumentException("Cannot delete attribute from parent of type " + parent.getClass().getName());
    }

    /**
     * 속성의 ID를 받아서 속성 객체를 반환한다.
     * @param attrId 속성 ID
     * @return 이전에 생성된 적 있는 {@link Attribute} 객체
     * @throws AttributeNotFoundException 속성을 찾을 수 없으면 발생
     */
    public Attribute getAttribute(Long attrId){

        // 유저 ID 조회
        Long workspaceId = SecurityUtil.getCurrentWorkspaceId();

        // 유저 ID와 attrId로 Attribute 객체 반환
        return attributeRepository.findByIdAndWorkspaceId(attrId, workspaceId)
                .orElseThrow(() -> new AttributeNotFoundException(attrId));
    }

    /**
     * 부모인 {@link SchemaElement}로부터 입력된 이름을 가진 속성을 반환한다.
     * @param name Attribute의 이름
     * @param parent 부모 {@link SchemaElement}
     * @return 부모인 {@link SchemaElement}가 가지고 있던 자식 {@link Attribute} 객체
     * @throws AttributeNotFoundException
     */
    public Attribute getAttributeFromParentByName(String name, SchemaElement parent) {
        if (parent instanceof EntityType entity){
            return entity.getAttributeByName(name);
        }
        else if (parent instanceof RelationshipType relationshipType){
            return relationshipType.getAttributeByName(name);
        }
        else {
            throw new AttributeNotFoundException(name);
        }
    }

    /**
     * 속성 ID로 해당 속성이 포함되어 있는 부모 객체 {@link SchemaElement} 형태로 반환
     * <p>루트 속성 및 중첩된 자식 속성 모두를 대상으로 최상위 부모 객체를 조회한다.</p>
     * <p>테이블에 owner_id가 명시되어 있지 않은 속성들에 대해서도 재귀적으로 parent_attribute_id를 조회하여
     * 루트 속성을 찾아내서 부모 {@link SchemaElement} 객체를 찾아낸다.</p>
     * @param attrId 속성 ID
     * @return IllegalArgumentException 부모를 찾을 수 없으면 발생
     */
    public SchemaElement getParent(Long attrId) {

        /*
            상속 구조 내에서 네이티브 쿼리로 엔티티 전체를 직접 조회할 경우, Hibernate가 ResultSet에서
            하위 클래스 Attribute의 필드 (ex: kind)를 매핑하려다
            column not found 예외를 발생시키는 문제가 발생하였기 때문에
            부모를 바로 Repository에서 가져오지 않고 ID를
            먼저 얻은다음 ID를 통해 객체를 가져오는 방식으로 우회한다.
         */

        // 1. 재귀 쿼리를 통해 최상위 owner_id(부모 ID) 확보
        Long parentId = attributeRepository.findRootOwnerId(attrId)
                .orElseThrow(() -> new IllegalArgumentException("부모 엔티티를 찾을 수 없는 속성 ID입니다: " + attrId));

        // userId 반환
        Long workspaceId = SecurityUtil.getCurrentWorkspaceId();

        // 2. SchemaElementRepository를 통해 실제 객체(EntityType/RelationshipType) 로드
        // dtype에 따른 다형성 객체 생성을 JPA가 처리함
        return schemaElementRepository.findByIdAndWorkspaceId(parentId, workspaceId)
                .orElseThrow(() -> new IllegalArgumentException("부모 객체가 존재하지 않습니다. ID: " + parentId));
    }

    public Attribute save(Attribute attr) {
        return attributeRepository.save(attr);
    }

    private Attribute resolveDeletionTarget(Attribute attr) {
        Attribute current = attr;

        while (current.getParentAttribute() != null
                && current.getParentAttribute().getChildAttributes().size() == 1) {
            current = current.getParentAttribute();
        }

        return current;
    }

    private void detachDeletionTarget(Attribute deletionTarget) {
        Attribute compositeParentAttr = deletionTarget.getParentAttribute();
        if (compositeParentAttr != null) {
            compositeParentAttr.removeChild(deletionTarget);
            return;
        }

        SchemaElement owner = getParent(deletionTarget.getId());
        deleteAttributeFromParent(owner, deletionTarget);
    }

//    @Transactional
//    public Attribute updateAttribute(Long attrId, SchemaElement newParent, String name, AttributeType type, List<Constraint> constraints) {
//
//        // find existing attribute
//        Attribute attr = getAttribute(attrId);
//
//        // remove attribute from parent
//        SchemaElement oldParent = getParent(attrId);
//
//        if (oldParent instanceof EntityType entity){
//            entity.deleteAttribute(attr);
//        }
//        else if (oldParent instanceof RelationshipType relationshipType){
//            relationshipType.deleteAttribute(attr);
//        }
//
//        // update attribute's details
//        attr.setName(name);
//        attr.setType(type);
//        attr.setConstraints(constraints);
//
//        // add attribute to new parent
//        if (newParent instanceof EntityType entity){
//            entity.addAttribute(attr);
//        }
//        else if (newParent instanceof RelationshipType relationshipType){
//            relationshipType.deleteAttribute(attr);
//        }
//        else {
//            throw new IllegalArgumentException("Parent is not a EntityType or RelationshipType");
//        }
//
//        return attr;
//    }
}
