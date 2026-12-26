package com.example.ERD_generator.ERDEngine.reader.support;

import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.ERDEngine.Domain.attribute.Attribute;
import com.example.ERD_generator.ERDEngine.reader.SchemaElementReader;
import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Attribute의 실제 owner를 source 변환 시점에 확정하는 resolver이다.
 * <p>
 * Attribute는 상위 복합 속성을 가질 수도 있고 Entity/Relationship에 직접 속할 수도 있으므로,
 * 이 판단을 source mapper 밖으로 분리해 owner 판별 책임을 한 곳에 모으기 위해 존재한다.
 */
@Component
@RequiredArgsConstructor
public class AttributeOwnerResolver {

    private final SchemaElementReader schemaElementReader;

    /**
     * 주어진 Attribute가 연결되어야 할 owner id와 owner type을 반환한다.
     * 최상위 소유 요소는 속성과 같은 작업 공간에서 찾는다.
     *
     * @param attribute 소유 요소를 찾을 속성
     * @return 바로 위 소유 요소의 id와 종류
     * @throws IllegalArgumentException 소유 요소가 없는 경우
     */
    public AttributeOwner resolve(Attribute attribute) {
        if (attribute.getParentAttribute() != null) {
            return new AttributeOwner(attribute.getParentAttribute().getId(), EntryType.ATTRIBUTE);
        }

        SchemaElement owner = schemaElementReader.getAttributeOwner(attribute.getId(), attribute.getWorkspaceId());
        return new AttributeOwner(owner.getId(), owner.getEntryType());
    }
}
