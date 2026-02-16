package com.example.ERD_generator.ERDEngine.Service;

import com.example.ERD_generator.ERDEngine.Domain.Attribute;
import com.example.ERD_generator.ERDEngine.Domain.Constraints.Constraint;
import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.Repository.AttributeRepository;
import com.example.ERD_generator.common.type.AttributeType;
import com.example.ERD_generator.common.type.ConstraintType;
import com.example.ERD_generator.security.SecurityUtil;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AttributeService {

    private final AttributeRepository attributeRepository;

    public AttributeService(AttributeRepository attributeRepository) {
        this.attributeRepository = attributeRepository;
    }

    @Transactional
    public Attribute createAttribute(SchemaElement parent, String name, AttributeType type, List<Constraint> constraints) {

        Long userId = SecurityUtil.getCurrentUserId();
        Attribute newAttr = new Attribute(name, userId, type, constraints);

        // 부모 타입 검증
        if (parent instanceof EntityType entity){
            entity.addAttribute(newAttr);
        }
        else if (parent instanceof RelationshipType relationshipType){
            relationshipType.addAttribute(newAttr);
        }
        else {
            throw new IllegalArgumentException("Parent is not a EntityType or RelationshipType");
        }

        return attributeRepository.save(newAttr);
    }

    @Transactional
    public void addConstraintToAttribute(Attribute attr, Constraint newConstraint) {

        attr.addConstraint(newConstraint);
    }

    @Transactional
    public void removeConstraintFromAttribute(Attribute attr, ConstraintType type) {

        attr.deleteConstraint(type);
    }

    @Transactional
    public void deleteAttribute(Long prevEntryId) {
        // get UserId
        Attribute attr = getAttribute(prevEntryId);

        SchemaElement parent = getParent(prevEntryId);

        if (parent instanceof EntityType entity){
            entity.deleteAttribute(attr);
        }
        else if (parent instanceof RelationshipType relationshipType){
            relationshipType.deleteAttribute(attr);
        }
    }

    public Attribute getAttribute(Long attrId){

        Long userId = SecurityUtil.getCurrentUserId();

        return attributeRepository.findByIdAndUserId(attrId, userId)
                .orElseThrow(() -> new IllegalArgumentException("attribute not found"));
    }

    public SchemaElement getParent(Long attrId){
        Long userId = SecurityUtil.getCurrentUserId();

        return attributeRepository.findParentByAttributeId(attrId, userId)
                .orElseThrow(() -> new IllegalArgumentException("parent not found"));
    }

    @Transactional
    public Attribute updateAttribute(Long attrId, SchemaElement newParent, String name, AttributeType type, List<Constraint> constraints) {

        // find existing attribute
        Attribute attr = getAttribute(attrId);

        // remove attribute from parent
        SchemaElement oldParent = getParent(attrId);

        if (oldParent instanceof EntityType entity){
            entity.deleteAttribute(attr);
        }
        else if (oldParent instanceof RelationshipType relationshipType){
            relationshipType.deleteAttribute(attr);
        }

        // update attribute's details
        attr.setName(name);
        attr.setType(type);
        attr.setConstraints(constraints);

        // add attribute to new parent
        if (newParent instanceof EntityType entity){
            entity.addAttribute(attr);
        }
        else if (newParent instanceof RelationshipType relationshipType){
            relationshipType.deleteAttribute(attr);
        }
        else {
            throw new IllegalArgumentException("Parent is not a EntityType or RelationshipType");
        }

        return attr;
    }
}
