package com.example.ERD_generator.user.workSpace.workSpaceLine;

import com.example.ERD_generator.user.workSpace.workSpaceLine.domain.LineBinding;

/**
 * 라인과 스키마 요소의 매핑 변경 계약을 나타낸다.
 * <p>
 * 현재 활성 흐름에서는 {@link WorkSpaceLineEditor}가 {@link LineBinding} 변경을 직접 처리한다.
 */
public interface LineMappingService {

    /**
     * 새 라인 바인딩을 생성한다.
     *
     * @param command 매핑 생성 입력
     * @return 생성된 라인 바인딩
     */
    LineBinding createBinding(LineMappingCommand command);

    /**
     * 기존 라인 바인딩을 변경한다.
     *
     * @param command 매핑 변경 입력
     * @return 변경된 라인 바인딩
     */
    LineBinding updateBinding(LineMappingCommand command);

    /**
     * 스키마 요소 id와 연결된 바인딩을 제거한다.
     *
     * @param schemaElementId 연결을 제거할 스키마 요소 id
     */
    void deleteBinding(Long schemaElementId);
}
