package com.example.ERD_generator.user.workSpace.workSpaceLine.dto;

import com.example.ERD_generator.user.workSpace.workSpaceLine.domain.WorkSpaceLine;

import java.util.List;

public record BlankLineCreateResult(
        WorkSpaceLine createdBlankLine,
        List<RebalancedLineInfo> rebalancedLines // 리밸런싱이 안 일어났다면 emptyList
) {
    public record RebalancedLineInfo(
            String lineId,
            Long newSortKey
    ) {}

    public static BlankLineCreateResult withoutRebalance(WorkSpaceLine line) {
        return new BlankLineCreateResult(line, List.of());
    }
}
