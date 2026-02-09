package com.example.ERD_generator.ERDEngine.Service;

import com.example.ERD_generator.ERDEngine.Domain.Attribute;
import com.example.ERD_generator.ERDEngine.Domain.Constraints.Constraint;
import com.example.ERD_generator.ERDEngine.Repository.AttributeRepository;
import com.example.ERD_generator.common.type.ConstraintType;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

@Service
public class AttributeService {

    private final AttributeRepository attributeRepository;

    public AttributeService(AttributeRepository attributeRepository) {
        this.attributeRepository = attributeRepository;
    }

    @Transactional
    public Attribute saveAttribute(Attribute attribute) {

        return attributeRepository.save(attribute);
    }

    @Transactional
    public void addConstraintToAttribute(Attribute attr, Constraint newConstraint) {

        attr.addConstraint(newConstraint);
    }

    @Transactional
    public void removeConstraintFromAttribute(Attribute attr, ConstraintType type) {

        attr.deleteConstraint(type);
    }

}
