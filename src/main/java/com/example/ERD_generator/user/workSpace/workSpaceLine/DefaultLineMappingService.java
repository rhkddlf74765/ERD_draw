package com.example.ERD_generator.user.workSpace.workSpaceLine;

import com.example.ERD_generator.user.workSpace.workSpaceLine.domain.LineBinding;

/**
 * 과거 라인 매핑 책임을 담당하던 기본 구현이다.
 * <p>
 * 현재는 {@link WorkSpaceLineEditor}가 라인과 스키마 요소 연결을 직접 변경하므로
 * 생성/수정 요청은 지원하지 않는다.
 */
public class DefaultLineMappingService implements LineMappingService {

    /**
     * 현재 구현에서는 사용하지 않는 생성 경로이다.
     *
     * @param command 매핑 생성 입력
     * @return 반환하지 않음
     */
    @Override
    public LineBinding createBinding(LineMappingCommand command) {
        throw unsupported();
    }

    /**
     * 현재 구현에서는 사용하지 않는 수정 경로이다.
     *
     * @param command 매핑 변경 입력
     * @return 반환하지 않음
     */
    @Override
    public LineBinding updateBinding(LineMappingCommand command) {
        throw unsupported();
    }

    /**
     * 삭제 대상 스키마 요소 id가 전달되었는지만 검증한다.
     *
     * @param schemaElementId 연결을 제거할 스키마 요소 id
     */
    @Override
    public void deleteBinding(Long schemaElementId) {
        if (schemaElementId == null) {
            throw new IllegalArgumentException("schemaElementId is required for delete");
        }
    }

    /**
     * 현재 매핑 책임이 다른 컴포넌트로 이동했음을 나타내는 예외를 만든다.
     *
     * @return 미지원 예외
     */
    private UnsupportedOperationException unsupported() {
        return new UnsupportedOperationException("Line mapping now binds SchemaElement through WorkSpaceLineEditor.");
    }
}
