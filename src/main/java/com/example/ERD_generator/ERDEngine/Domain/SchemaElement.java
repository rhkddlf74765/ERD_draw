package com.example.ERD_generator.ERDEngine.Domain;

import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name="schema_element")
@Inheritance(strategy = InheritanceType.JOINED)
@DiscriminatorColumn(name = "dtype")
@Getter @Setter
/**
 * Erd 구성 요소의 최상위 공통 추상 클래스
 * <br>[설계 구조]
 * <br>Joined table 전략 사용: 공통 필드는 부모 테이블에서 관리한다.
 * <br>상세 클래스는 자식 테이블에 분산하여 데이터 정규화 유지한다.
 *
 *
 */
public abstract class SchemaElement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    protected Long id;

    /**
     * name은 nullable 하지 않도록 설정한다.
     * 동일한 이름의 엔트리가 생성되어도 사용자 별로 다른 객체가 되므로 unique를 설정하지 않음
     */
    @Column(name="name", nullable = false)
    protected String name;

    /**
     * 상위 계층에서 DB에서 가져온 객체가 어느 타입을 나타내는지 가리키기 위해 존재
     * <br>읽기 용도로 저장된다.
     * <br>프로토타입 구현 이후에 삭제해도 무방하다. (DiscriminatorColumn과 겹침)
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "entry_type", nullable = false)
    protected EntryType entryType;


    @Column(name = "workspace_id", nullable = false)
    protected Long workspaceId;

    public SchemaElement() {}

    public SchemaElement(String name, EntryType entryType, Long workspaceId)
    {
        this.name = name;
        this.entryType = entryType;
        this.workspaceId = workspaceId;
    }

    public abstract <R> R accept(SchemaElementVisitor<R> visitor);

}
