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
     * EntityType 수정을 요청한다.
     */
    record UpdateEntityCommand(
            Long targetElementId,
            ParsedEntityDTO parsedDTO
    ) implements UpdateSchemaCommand {
    }

    /**
     * RelationshipType 수정을 요청한다.
     */
    record UpdateRelationshipCommand(
            Long targetElementId,
            ParsedRelationshipDTO parsedDTO
    ) implements UpdateSchemaCommand {
    }

    /**
     * Attribute 수정을 요청한다.
     * ownerElementId는 새 Attribute가 소속될 EntityType 또는 RelationshipType의 ID다.
     */
    record UpdateAttributeCommand(
            Long targetElementId,
            ParsedAttributeDTO parsedDTO,
            Long ownerElementId
    ) implements UpdateSchemaCommand {
    }
}
