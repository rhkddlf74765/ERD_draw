package com.example.ERD_generator.ERDEngine.command;

import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedAttributeDTO;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedDTO;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedEntityDTO;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedRelationshipDTO;

/**
 * ParsedDTO와 application 계층에서 계산한 부가 정보를 타입별 command로 변환한다.
 * ERDEngine 내부가 line 같은 외부 모델을 알지 않도록 경계를 만든다.
 */
public final class SchemaCommandFactory {

    private SchemaCommandFactory() {
    }

    /**
     * ParsedDTO 타입에 맞는 생성 command를 만든다.
     *
     * @param parsedDTO      파싱한 줄
     * @param ownerElementId 속성이 붙을 엔티티나 관계의 id. 속성이 아니면 null
     * @param workspaceId    요소를 저장할 작업 공간 id
     * @return 타입별 생성 command
     * @throws IllegalArgumentException 생성할 수 없는 줄 종류인 경우
     */
    public static CreateSchemaCommand create(ParsedDTO parsedDTO, Long ownerElementId, Long workspaceId) {
        return switch (parsedDTO.getEntryType()) {
            case ENTITY -> new CreateSchemaCommand.CreateEntityCommand((ParsedEntityDTO) parsedDTO, workspaceId);
            case RELATIONSHIP -> new CreateSchemaCommand.CreateRelationshipCommand(
                    (ParsedRelationshipDTO) parsedDTO,
                    workspaceId
            );
            case ATTRIBUTE -> new CreateSchemaCommand.CreateAttributeCommand(
                    (ParsedAttributeDTO) parsedDTO,
                    ownerElementId,
                    workspaceId
            );
            default -> throw new IllegalArgumentException("Invalid EntryType: " + parsedDTO.getEntryType());
        };
    }

    /**
     * ParsedDTO 타입과 기존 element ID에 맞는 수정 command를 만든다.
     * 매개변수가 네 개지만 모두 command 필드로 그대로 옮겨지므로 묶지 않는다.
     *
     * @param targetElementId 고칠 요소 id
     * @param parsedDTO       파싱한 새 줄
     * @param ownerElementId  속성이 붙을 엔티티나 관계의 id. 속성이 아니면 null
     * @param workspaceId     고칠 요소가 속한 작업 공간 id
     * @return 타입별 수정 command
     * @throws IllegalArgumentException 수정할 수 없는 줄 종류인 경우
     */
    public static UpdateSchemaCommand update(
            Long targetElementId,
            ParsedDTO parsedDTO,
            Long ownerElementId,
            Long workspaceId
    ) {
        return switch (parsedDTO.getEntryType()) {
            case ENTITY -> new UpdateSchemaCommand.UpdateEntityCommand(
                    targetElementId,
                    (ParsedEntityDTO) parsedDTO,
                    workspaceId
            );
            case RELATIONSHIP -> new UpdateSchemaCommand.UpdateRelationshipCommand(
                    targetElementId,
                    (ParsedRelationshipDTO) parsedDTO,
                    workspaceId
            );
            case ATTRIBUTE -> new UpdateSchemaCommand.UpdateAttributeCommand(
                    targetElementId,
                    (ParsedAttributeDTO) parsedDTO,
                    ownerElementId,
                    workspaceId
            );
            default -> throw new IllegalArgumentException("Invalid EntryType: " + parsedDTO.getEntryType());
        };
    }
}
