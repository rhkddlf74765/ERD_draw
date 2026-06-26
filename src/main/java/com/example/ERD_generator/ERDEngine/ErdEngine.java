package com.example.ERD_generator.ERDEngine;

import com.example.ERD_generator.ERDEngine.Domain.Constraints.Constraint;
import com.example.ERD_generator.ERDEngine.Domain.EntityType;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipParticipant;
import com.example.ERD_generator.ERDEngine.Domain.Relationship.RelationshipType;
import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.ERDEngine.Domain.attribute.AttributeKind;
import com.example.ERD_generator.ERDEngine.repository.SchemaElementRepository;
import com.example.ERD_generator.ERDEngine.repository.RelationshipRepository;
import com.example.ERD_generator.ERDEngine.service.AttributeService;
import com.example.ERD_generator.ERDEngine.service.EntityTypeService;
import com.example.ERD_generator.ERDEngine.service.RelationshipService;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedAttributeDTO;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedDTO;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedEntityDTO;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedParticipantDTO;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedRelationshipDTO;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.parsedConstraintDTO.ParsedConstraintDTO;
import com.example.ERD_generator.applicationLayer.WorkSpaceLineQueryService;
import com.example.ERD_generator.common.ConstraintFactory;
import com.example.ERD_generator.common.type.AttributeType;
import com.example.ERD_generator.user.workSpace.workSpaceLine.domain.WorkSpaceLine;
import jakarta.transaction.Transactional;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ErdEngine {

    private final EntityTypeService entityTypeService;
    private final AttributeService attributeService;
    private final RelationshipService relationshipService;
    private final RelationshipRepository relationshipRepository;
    private final SchemaElementRepository schemaElementRepository;
    private final WorkSpaceLineQueryService workSpaceLineQueryService;

    @Transactional
    public SchemaElement add(Long workspaceId, ParsedDTO dto, WorkSpaceLine line) {
        return switch (dto.getEntryType()) {
            case ENTITY -> addEntity((ParsedEntityDTO) dto);
            case RELATIONSHIP -> addRelationship((ParsedRelationshipDTO) dto);
            case ATTRIBUTE -> addAttribute(workspaceId, (ParsedAttributeDTO) dto, line);
            default -> throw new IllegalArgumentException("Invalid EntryType: " + dto.getEntryType());
        };
    }

    @Transactional
    public SchemaElement update(Long workspaceId, ParsedDTO dto, WorkSpaceLine line) {
        Long existingId = resolveElementId(line);
        SchemaElement existing = getEntry(existingId);

        if (!existing.getEntryType().equals(dto.getEntryType())) {
            throw new IllegalArgumentException("Type mismatch");
        }

        return switch (existing.getEntryType()) {
            case ENTITY -> {
                entityTypeService.updateEntityTypeName(existingId, ((ParsedEntityDTO) dto).getName());
                yield getEntry(existingId);
            }
            case RELATIONSHIP -> {
                relationshipService.deleteRelationship(existingId);
                yield addRelationship((ParsedRelationshipDTO) dto);
            }
            case ATTRIBUTE -> existing;
            default -> throw new IllegalArgumentException("Invalid EntryType: " + existing.getEntryType());
        };
    }

    public SchemaElement getEntry(Long entryId) {
        return schemaElementRepository.findById(entryId)
                .orElseThrow(() -> new IllegalArgumentException("Invalid EntryId: " + entryId));
    }

    @Transactional
    public Set<Long> collectAffectedElementIds(Long rootElementId) {
        Set<Long> affectedIds = new HashSet<>();
        collectAffectedElementIds(getEntry(rootElementId), affectedIds);
        return affectedIds;
    }

    @Transactional
    public SchemaElement delete(Long workspaceId, WorkSpaceLine line) {
        Long prevEntryId = resolveElementId(line);
        return deleteByElementId(prevEntryId);
    }

    @Transactional
    public SchemaElement deleteByElementId(Long prevEntryId) {
        SchemaElement prevEntry = getEntry(prevEntryId);

        if (prevEntry instanceof EntityType) {
            relationshipService.deleteRelationshipByEntity(prevEntryId);
            entityTypeService.deleteEntityType(prevEntryId);
        } else if (prevEntry instanceof Attribute) {
            attributeService.deleteAttribute(prevEntryId);
        } else if (prevEntry instanceof RelationshipType) {
            relationshipService.deleteRelationship(prevEntryId);
        } else {
            throw new IllegalArgumentException("[delete] Invalid EntryType: " + prevEntry);
        }

        return prevEntry;
    }

    private EntityType addEntity(ParsedEntityDTO dto) {
        return entityTypeService.createEntityType(dto.getName());
    }

    private RelationshipType addRelationship(ParsedRelationshipDTO dto) {
        List<RelationshipParticipant> participants = dto.getParticipantDTOS().stream()
                .map(this::createParticipant)
                .toList();

        return relationshipService.createRelationship(dto.getName(), participants);
    }

    public SchemaElement getParentForAttribute(Long attributeId) {
        return attributeService.getParent(attributeId);
    }

    public RelationshipParticipant createParticipant(ParsedParticipantDTO dto) {
        EntityType entity = entityTypeService.getEntityByName(dto.getEntityName());

        return new RelationshipParticipant(
                dto.getCardi(),
                entity,
                dto.getParticipation()
        );
    }

    @Transactional
    protected Attribute addAttribute(Long workspaceId, ParsedAttributeDTO dto, WorkSpaceLine line) {
        Long parentId = findParentElementId(line);
        SchemaElement parent = getEntry(parentId);
        AttributeKind kind = dto.getAttributeKind();

        Attribute newAttr;

        if (kind == AttributeKind.COMPOSITE) {
            newAttr = attributeService.createCompositeAttribute(dto.getName());
            attributeService.injectAttributeToParent(parent, newAttr);
            return attributeService.save(newAttr);
        }

        boolean needParentAttribute = dto.getChildName() != null;
        String attrName = needParentAttribute ? dto.getChildName() : dto.getName();

        List<Constraint> constraints = dto.getConstraints().stream()
                .map(this::createConstraint)
                .toList();

        newAttr = createNonCompositeAttribute(attrName, dto.getAttributeType(), kind);
        attributeService.injectConstraintsToAttribute(newAttr, constraints);

        if (needParentAttribute) {
            Attribute compositeAttribute = attributeService.getAttributeFromParentByName(dto.getName(), parent);

            if (compositeAttribute == null) {
                compositeAttribute = attributeService.createCompositeAttribute(dto.getName());
                attributeService.injectAttributeToParent(parent, compositeAttribute);
                compositeAttribute = attributeService.save(compositeAttribute);
            }

            attributeService.addChildAttributeToComposite(compositeAttribute, newAttr);
            Attribute savedNewAttr = attributeService.save(newAttr);
            return savedNewAttr;
        }

        attributeService.injectAttributeToParent(parent, newAttr);
        return attributeService.save(newAttr);
    }

    private Attribute createNonCompositeAttribute(String attrName, AttributeType attributeType, AttributeKind kind) {
        if (kind == AttributeKind.MULTIVALUED) {
            return attributeService.createMultiAttribute(attrName, attributeType);
        }
        if (kind == AttributeKind.SINGLEVALUED) {
            return attributeService.createSingleAttribute(attrName, attributeType);
        }
        throw new IllegalArgumentException("Unsupported attribute kind: " + kind);
    }

    private Constraint createConstraint(ParsedConstraintDTO dto) {
        return ConstraintFactory.createConstraint(dto.getType(), dto.getValues());
    }

    private void collectAffectedElementIds(SchemaElement schemaElement, Set<Long> affectedIds) {
        if (schemaElement == null || schemaElement.getId() == null || !affectedIds.add(schemaElement.getId())) {
            return;
        }

        if (schemaElement instanceof EntityType entityType) {
            entityType.getAttributes().forEach(attribute -> collectAffectedElementIds(attribute, affectedIds));
            relationshipRepository.findAllByEntityId(entityType.getId())
                    .forEach(relationship -> collectAffectedElementIds(relationship, affectedIds));
            return;
        }

        if (schemaElement instanceof RelationshipType relationshipType) {
            relationshipType.getAttributes().forEach(attribute -> collectAffectedElementIds(attribute, affectedIds));
            return;
        }

        if (schemaElement instanceof Attribute attribute) {
            attribute.getChildAttributes().forEach(child -> collectAffectedElementIds(child, affectedIds));
        }
    }

    private Long resolveElementId(WorkSpaceLine line) {
        if (line.getSchemaElement() == null) {
            throw new IllegalArgumentException("line does not reference a schema element: " + line.getLineId());
        }
        return line.getSchemaElement().getId();
    }

    private Long findParentElementId(WorkSpaceLine line) {
        return workSpaceLineQueryService.findParentCandidateBefore(line).getSchemaElement().getId();
    }
}
