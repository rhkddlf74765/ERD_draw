package com.example.ERD_generator.application.Transformer.erd2rel;

import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.application.Transformer.Transformer;
import com.example.ERD_generator.security.SecurityUtil;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class EtoRTransformer implements Transformer<SchemaElement, RelationalMappingResult> {

    private RelationalMappingSpecifier relationalMappingSpecifier;
    private RelationalAssembler relationalAssembler;
    private RelationalContextLoader relationalContextLoader;
    private RelationalValidator relationalValidator;


    /**
     * {@link SchemaElement}를 relational model로 매핑하기 위한 파이프라인 구성
     * @param source
     * @return
     */
    @Override
    public RelationalMappingResult transform(SchemaElement source) {

        // get userId
        Long userId = SecurityUtil.getCurrentUserId();

        // mapping request 생성
        MappingRequest<SchemaElement> request = new MappingRequest<>(source, userId);

        // 전달받은 SchemaElement에 대해 수행해야 하는 작업 명령 정의
        RelationalMappingBlueprint blueprint = relationalMappingSpecifier.convert(request, null);

        // 명령을 수행하기 위해 필요한 객체 탐색하여 반환
        RelationalMappingContext context = relationalContextLoader.load(blueprint, userId);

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
