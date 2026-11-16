package com.example.ERD_generator.application.Transformer.erd2rel;

import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.application.Transformer.Transformer;
import com.example.ERD_generator.application.Transformer.erd2rel.model.MappingRequest;
import com.example.ERD_generator.application.Transformer.erd2rel.model.RelationalMappingBlueprint;
import com.example.ERD_generator.application.Transformer.erd2rel.model.RelationalMappingContext;
import com.example.ERD_generator.application.Transformer.erd2rel.model.RelationalMappingResult;
import com.example.ERD_generator.application.Transformer.erd2rel.pipeline.RelationalAssembler;
import com.example.ERD_generator.application.Transformer.erd2rel.pipeline.RelationalContextLoader;
import com.example.ERD_generator.application.Transformer.erd2rel.pipeline.RelationalMappingSpecifier;
import com.example.ERD_generator.application.Transformer.erd2rel.pipeline.RelationalValidator;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class EtoRTransformer implements Transformer<SchemaElement, RelationalMappingResult> {

    private final RelationalMappingSpecifier relationalMappingSpecifier;
    private final RelationalAssembler relationalAssembler;
    private final RelationalContextLoader relationalContextLoader;
    private final RelationalValidator relationalValidator;


    /**
     * {@link SchemaElement}를 relational model로 매핑하기 위한 파이프라인 구성
     * @param source
     * @return
     */
    @Transactional
    @Override
    public RelationalMappingResult transform(SchemaElement source) {
        return transform(source, source.getWorkspaceId());
    }

    @Transactional
    public RelationalMappingResult transform(SchemaElement source, Long workspaceId) {
        // mapping request 생성
        MappingRequest<SchemaElement> request = new MappingRequest<>(source, workspaceId);

        // 전달받은 SchemaElement에 대해 수행해야 하는 작업 명령 정의
        RelationalMappingBlueprint blueprint = relationalMappingSpecifier.convert(request);

        // 명령을 수행하기 위해 필요한 객체 탐색하여 반환
        RelationalMappingContext context = relationalContextLoader.load(blueprint, workspaceId);

        // 실제 명령 수행
        RelationalMappingResult result = relationalAssembler.assemble(blueprint, context);

        // 유효성 검증
//        relationalValidator.validate(result);
//
//        // DB 저장
//        save(result);

        return result;
    }
}
