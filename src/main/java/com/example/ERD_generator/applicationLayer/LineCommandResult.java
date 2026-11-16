package com.example.ERD_generator.applicationLayer;

import com.example.ERD_generator.user.workSpace.workSpaceLine.domain.WorkSpaceLine;
import com.example.ERD_generator.user.workSpace.workSpaceLine.dto.BlankLineCreateResult;

import java.util.List;

public sealed interface LineCommandResult
        permits LineCommandResult.BlankLineInserted,
                LineCommandResult.LineCreated,
                LineCommandResult.LineUpdated,
                LineCommandResult.LineDeleted {

    /**
     * 리밸런싱으로 인해 sortKey가 변경된 라인 정보
     * @param lineId
     * @param newSortKey
     */
    record RebalancedLine(
            String lineId,
            Long newSortKey
    ) {}

    /**
     * 빈 라인 생성 결과
     * - 생성된 라인 정보
     * - 빈 라인 생성 과정에서 리밸런싱이 발생했다면 변경된 라인 목록 포함
     * @param lineId
     * @param sortKeyValue
     */
    record BlankLineInserted(
            String lineId,
            Long sortKeyValue,
            List<RebalancedLine> rebalancedLines
    ) implements LineCommandResult {
        // LineEditor의 결과를 받아 DTO로 변환하는 정적 팩토리 메서드
        public static BlankLineInserted from(BlankLineCreateResult result) {
            WorkSpaceLine line = result.createdBlankLine();

            List<RebalancedLine> rebalancedList = result.rebalancedLines().stream()
                    .map(r -> new RebalancedLine(r.lineId(), r.newSortKey()))
                    .toList();

            return new BlankLineInserted(line.getLineId(), line.getSortKey().getValue(), rebalancedList);
        }
    }

    /**
     * 2. 라인 생성/입력 결과
     * - nextBlankLine 내부에 rebalancedLines가 들어있어 자연스럽게 전달됨
     */
    record LineCreated(
            boolean isSuccess,
            BlankLineInserted nextBlankLine
    ) implements LineCommandResult { }

    /**
     * 3. 라인 수정 결과
     */
    record LineUpdated(
            boolean isSuccess,
            BlankLineInserted nextBlankLine,
            List<String> deletedLineIds
    ) implements LineCommandResult {
        /** same text: 기존 text와 동일할 때 (도메인 수정 없이 다음 빈 라인만 생성) */
        public static LineUpdated sameText(BlankLineInserted nextBlankLine) {
            return new LineUpdated(true, nextBlankLine, List.of());
        }

        /** in-place: 단순 성공/실패 응답만 반환 */
        public static LineUpdated inPlace(boolean isSuccess) {
            return new LineUpdated(isSuccess, null, List.of());
        }

        /** replace: 성공/실패 + 연쇄 삭제된 라인 ID 리스트 (sortkey 내림차순) */
        public static LineUpdated replace(boolean isSuccess, List<String> deletedLineIds) {
            return new LineUpdated(isSuccess, null, deletedLineIds);
        }
    }

    /**
     * 4. 라인 삭제 결과
     */
    record LineDeleted(
            List<String> deletedLineIds,
            BlankLineInserted createdBlankLine
    ) implements LineCommandResult {}
}
