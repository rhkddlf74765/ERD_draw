package com.example.ERD_generator.ERDEngine.command;

import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedAttributeDTO;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedDTO;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedEntityDTO;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedRelationshipDTO;

/**
 * SchemaElement 생성을 요청하는 명령 객체의 공통 타입이다.
 * 생성 대상 타입별로 필요한 입력이 다르므로 하위 record로 분리한다.
 */
public sealed interface CreateSchemaCommand
        permits CreateSchemaCommand.CreateEntityCommand,
        CreateSchemaCommand.CreateRelationshipCommand,
        CreateSchemaCommand.CreateAttributeCommand {

    /**
     * 생성에 사용할 파싱 결과 DTO를 반환한다.
     */
    ParsedDTO parsedDTO();

    /**
     * 생성한 요소를 저장할 작업 공간 id를 반환한다.
     * 사용자가 마지막으로 선택한 작업 공간이 아니라 요청 주소의 작업 공간이다. 두 탭에서 다른 작업 공간을 편집해도 섞이지 않게 한다.
     */
    Long workspaceId();

    /**
     * EntityType 생성을 요청한다.
     */
    record CreateEntityCommand(
            ParsedEntityDTO parsedDTO,
            Long workspaceId
    ) implements CreateSchemaCommand {
    }

    /**
     * RelationshipType 생성을 요청한다.
     */
    record CreateRelationshipCommand(
            ParsedRelationshipDTO parsedDTO,
            Long workspaceId
    ) implements CreateSchemaCommand {
    }

    /**
     * Attribute 생성을 요청한다.
     * ownerElementId는 Attribute가 소속될 EntityType 또는 RelationshipType의 ID다.
     */
    record CreateAttributeCommand(
            ParsedAttributeDTO parsedDTO,
            Long ownerElementId,
            Long workspaceId
    ) implements CreateSchemaCommand {
    }
}
