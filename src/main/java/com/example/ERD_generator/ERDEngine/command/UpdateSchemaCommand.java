package com.example.ERD_generator.ERDEngine.command;

import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedAttributeDTO;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedDTO;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedEntityDTO;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedRelationshipDTO;

/**
 * SchemaElement 수정을 요청하는 명령 객체의 공통 타입이다.
 * 현재 MVP에서는 수정 동작을 삭제 후 재생성으로 수행한다.
 */
public sealed interface UpdateSchemaCommand
        permits UpdateSchemaCommand.UpdateEntityCommand,
        UpdateSchemaCommand.UpdateRelationshipCommand,
        UpdateSchemaCommand.UpdateAttributeCommand {

    /**
     * 수정 대상이 되는 기존 SchemaElement ID를 반환한다.
     */
    Long targetElementId();

    /**
     * 새로 반영할 파싱 결과 DTO를 반환한다.
     */
    ParsedDTO parsedDTO();

    /**
     * 수정할 요소가 속한 작업 공간 id를 반환한다.
     * 사용자가 마지막으로 선택한 작업 공간이 아니라 요청 주소의 작업 공간이다. 두 탭에서 다른 작업 공간을 편집해도 섞이지 않게 한다.
     */
    Long workspaceId();

    /**
     * EntityType 수정을 요청한다.
     */
    record UpdateEntityCommand(
            Long targetElementId,
            ParsedEntityDTO parsedDTO,
            Long workspaceId
    ) implements UpdateSchemaCommand {
    }

    /**
     * RelationshipType 수정을 요청한다.
     */
    record UpdateRelationshipCommand(
            Long targetElementId,
            ParsedRelationshipDTO parsedDTO,
            Long workspaceId
    ) implements UpdateSchemaCommand {
    }

    /**
     * Attribute 수정을 요청한다.
     * ownerElementId는 새 Attribute가 소속될 EntityType 또는 RelationshipType의 ID다.
     */
    record UpdateAttributeCommand(
            Long targetElementId,
            ParsedAttributeDTO parsedDTO,
            Long ownerElementId,
            Long workspaceId
    ) implements UpdateSchemaCommand {
    }
}
