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
     */
    public static CreateSchemaCommand create(ParsedDTO parsedDTO, Long ownerElementId) {
        return switch (parsedDTO.getEntryType()) {
            case ENTITY -> new CreateSchemaCommand.CreateEntityCommand((ParsedEntityDTO) parsedDTO);
            case RELATIONSHIP -> new CreateSchemaCommand.CreateRelationshipCommand((ParsedRelationshipDTO) parsedDTO);
            case ATTRIBUTE -> new CreateSchemaCommand.CreateAttributeCommand((ParsedAttributeDTO) parsedDTO, ownerElementId);
            default -> throw new IllegalArgumentException("Invalid EntryType: " + parsedDTO.getEntryType());
        };
    }

    /**
     * ParsedDTO 타입과 기존 element ID에 맞는 수정 command를 만든다.
     */
    public static UpdateSchemaCommand update(Long targetElementId, ParsedDTO parsedDTO, Long ownerElementId) {
        return switch (parsedDTO.getEntryType()) {
            case ENTITY -> new UpdateSchemaCommand.UpdateEntityCommand(targetElementId, (ParsedEntityDTO) parsedDTO);
            case RELATIONSHIP -> new UpdateSchemaCommand.UpdateRelationshipCommand(targetElementId, (ParsedRelationshipDTO) parsedDTO);
            case ATTRIBUTE -> new UpdateSchemaCommand.UpdateAttributeCommand(
                    targetElementId,
                    (ParsedAttributeDTO) parsedDTO,
                    ownerElementId
            );
            default -> throw new IllegalArgumentException("Invalid EntryType: " + parsedDTO.getEntryType());
        };
    }
}
