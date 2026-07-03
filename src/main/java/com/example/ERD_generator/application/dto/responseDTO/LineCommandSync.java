package com.example.ERD_generator.application.dto.responseDTO;

import com.example.ERD_generator.user.workSpace.workSpaceLine.domain.WorkSpaceLine;
import java.util.ArrayList;
import java.util.List;

/**
 * 라인 상태, 라인 매핑, 라인 patch 명령을 함께 전달하는 응답 DTO이다.
 *
 * @param lines 클라이언트가 보유해야 하는 라인 상태 목록
 * @param lineMappings 라인과 스키마 요소 매핑 목록
 * @param lineCommands 클라이언트가 부분 반영할 수 있는 라인 patch 명령 목록
 */
public record LineCommandSync(
        List<LineStateResponse> lines,
        List<LineMappingSnapshot> lineMappings,
        List<LineCommandPatch> lineCommands
) {

    /**
     * 라인 변경이 없는 빈 동기화 정보를 만든다.
     *
     * @return 빈 라인 동기화 DTO
     */
    public static LineCommandSync empty() {
        return new LineCommandSync(List.of(), List.of(), List.of());
    }

    /**
     * 전체 라인 상태와 매핑만 포함하는 동기화 정보를 만든다.
     *
     * @param lines 전체 라인 상태 목록
     * @param lineMappings 전체 라인 매핑 목록
     * @return 라인 동기화 DTO
     */
    public static LineCommandSync full(
            List<LineStateResponse> lines,
            List<WorkSpaceLine> lineMappings
    ) {
        return new LineCommandSync(
                copy(lines),
                toLineMappings(lineMappings),
                List.of()
        );
    }

    /**
     * 변경된 라인과 매핑을 patch 명령으로 포함하는 동기화 정보를 만든다.
     *
     * @param lines 전체 라인 상태 목록
     * @param lineMappings 전체 라인 매핑 목록
     * @param changedLines 변경된 라인 상태 목록
     * @param changedMappings 변경된 라인 매핑 목록
     * @return 라인 동기화 DTO
     */
    public static LineCommandSync changed(
            List<LineStateResponse> lines,
            List<WorkSpaceLine> lineMappings,
            List<LineStateResponse> changedLines,
            List<LineMappingSnapshot> changedMappings
    ) {
        List<LineCommandPatch> commands = new ArrayList<>();
        for (LineStateResponse line : copy(changedLines)) {
            commands.add(line.content().isEmpty() ? LineCommandPatch.insert(line) : LineCommandPatch.update(line));
        }
        copy(changedMappings).forEach(mapping -> commands.add(LineCommandPatch.updateMapping(mapping)));

        return new LineCommandSync(
                copy(lines),
                toLineMappings(lineMappings),
                List.copyOf(commands)
        );
    }

    /**
     * 삭제된 라인 id를 remove patch 명령으로 포함하는 동기화 정보를 만든다.
     *
     * @param lines 전체 라인 상태 목록
     * @param lineMappings 전체 라인 매핑 목록
     * @param removedLineIds 삭제된 라인 id 목록
     * @return 라인 동기화 DTO
     */
    public static LineCommandSync removed(
            List<LineStateResponse> lines,
            List<LineMappingSnapshot> lineMappings,
            List<String> removedLineIds
    ) {
        List<LineCommandPatch> commands = copy(removedLineIds).stream()
                .map(LineCommandPatch::remove)
                .toList();

        return new LineCommandSync(
                copy(lines),
                copy(lineMappings),
                commands
        );
    }

    /**
     * 기존 동기화 정보에 삭제 patch 명령을 추가한다.
     *
     * @param removedLineIds 삭제된 라인 id 목록
     * @return 삭제 patch가 추가된 라인 동기화 DTO
     */
    public LineCommandSync withRemovedLineIds(List<String> removedLineIds) {
        if (removedLineIds == null || removedLineIds.isEmpty()) {
            return this;
        }

        List<LineCommandPatch> commands = new ArrayList<>(lineCommands);
        removedLineIds.forEach(lineId -> commands.add(LineCommandPatch.remove(lineId)));

        return new LineCommandSync(lines, lineMappings, List.copyOf(commands));
    }

    private static <T> List<T> copy(List<T> values) {
        return values == null ? List.of() : List.copyOf(values);
    }

    private static List<LineMappingSnapshot> toLineMappings(List<WorkSpaceLine> lines) {
        if (lines == null || lines.isEmpty()) {
            return List.of();
        }

        return lines.stream()
                .map(LineMappingSnapshot::from)
                .toList();
    }
}
