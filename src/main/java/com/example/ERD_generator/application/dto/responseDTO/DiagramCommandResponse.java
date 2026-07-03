package com.example.ERD_generator.application.dto.responseDTO;

import com.example.ERD_generator.diagram.domain.DiagramData;
import java.util.List;

/**
 * 다이어그램 command 처리 결과를 클라이언트에 전달하는 응답 DTO이다.
 *
 * @param message command 결과 메시지
 * @param diagram ERD 다이어그램 변경 데이터
 * @param diagramDelta diagram 필드가 전체 다이어그램이 아니라 patch인지 여부
 * @param removedDiagramNodeIds 클라이언트에서 제거해야 하는 다이어그램 노드 id 목록
 * @param relationalDiagram 관계형 다이어그램 데이터
 * @param sqlContent 생성된 SQL 문자열
 * @param repoA 예약 필드
 * @param repoB 예약 필드
 * @param lines 라인 상태 목록
 * @param lineMappings 라인과 스키마 요소 매핑 목록
 * @param removedLineNumbers 삭제된 라인 번호 목록
 * @param lineCommands 부분 반영 가능한 라인 patch 명령 목록
 * @param rebaseRequired 클라이언트 전체 재정렬 필요 여부
 */
public record DiagramCommandResponse(
        String message,
        DiagramData diagram,
        boolean diagramDelta,
        List<String> removedDiagramNodeIds,
        DiagramData relationalDiagram,
        String sqlContent,
        List<Object> repoA,
        List<Object> repoB,
        List<LineStateResponse> lines,
        List<LineMappingSnapshot> lineMappings,
        List<Integer> removedLineNumbers,
        List<LineCommandPatch> lineCommands,
        boolean rebaseRequired
) {

    /**
     * 빈 라인 삽입처럼 다이어그램 변경이 없는 command 응답을 만든다.
     *
     * @param message 응답 메시지
     * @param lineSync 라인 동기화 정보
     * @param rebaseRequired 클라이언트 전체 재정렬 필요 여부
     * @return command 응답
     */
    public static DiagramCommandResponse lineOnly(
            String message,
            LineCommandSync lineSync,
            boolean rebaseRequired
    ) {
        return schemaCommand(
                message,
                null,
                false,
                List.of(),
                lineSync,
                List.of(),
                rebaseRequired
        );
    }

    /**
     * ERD 다이어그램 mutation을 포함하는 command 응답을 만든다.
     *
     * @param message 응답 메시지
     * @param diagramData 다이어그램 patch 데이터
     * @param removedDiagramNodeIds 제거해야 하는 다이어그램 노드 id 목록
     * @param lineSync 라인 동기화 정보
     * @param removedLineNumbers 삭제된 라인 번호 목록
     * @param rebaseRequired 클라이언트 전체 재정렬 필요 여부
     * @return command 응답
     */
    public static DiagramCommandResponse schemaChanged(
            String message,
            DiagramData diagramData,
            List<String> removedDiagramNodeIds,
            LineCommandSync lineSync,
            List<Integer> removedLineNumbers,
            boolean rebaseRequired
    ) {
        return schemaCommand(
                message,
                diagramData,
                true,
                removedDiagramNodeIds,
                lineSync,
                removedLineNumbers,
                rebaseRequired
        );
    }

    /**
     * 관계형 다이어그램 생성 command 응답을 만든다.
     *
     * @param message 응답 메시지
     * @param relationalDiagram 관계형 다이어그램 데이터
     * @param lineSync 라인 동기화 정보
     * @return command 응답
     */
    public static DiagramCommandResponse relationalDiagram(
            String message,
            DiagramData relationalDiagram,
            LineCommandSync lineSync
    ) {
        LineCommandSync safeLineSync = lineSync == null ? LineCommandSync.empty() : lineSync;
        return new DiagramCommandResponse(
                message,
                null,
                false,
                List.of(),
                relationalDiagram,
                null,
                List.of(),
                List.of(),
                safeLineSync.lines(),
                safeLineSync.lineMappings(),
                List.of(),
                safeLineSync.lineCommands(),
                false
        );
    }

    /**
     * SQL 생성 command 응답을 만든다.
     *
     * @param message 응답 메시지
     * @param relationalDiagram 관계형 다이어그램 데이터
     * @param sqlContent 생성된 SQL 문자열
     * @param lineSync 라인 동기화 정보
     * @return command 응답
     */
    public static DiagramCommandResponse sql(
            String message,
            DiagramData relationalDiagram,
            String sqlContent,
            LineCommandSync lineSync
    ) {
        LineCommandSync safeLineSync = lineSync == null ? LineCommandSync.empty() : lineSync;
        return new DiagramCommandResponse(
                message,
                null,
                false,
                List.of(),
                relationalDiagram,
                sqlContent,
                List.of(),
                List.of(),
                safeLineSync.lines(),
                safeLineSync.lineMappings(),
                List.of(),
                safeLineSync.lineCommands(),
                false
        );
    }

    /**
     * 스키마 command 공통 응답을 만든다.
     *
     * @param message 응답 메시지
     * @param diagramData ERD 다이어그램 데이터
     * @param diagramDelta diagram patch 여부
     * @param removedDiagramNodeIds 삭제된 다이어그램 노드 id 목록
     * @param lineSync 라인 동기화 정보
     * @param removedLineNumbers 삭제된 라인 번호 목록
     * @param rebaseRequired 클라이언트 전체 재정렬 필요 여부
     * @return command 응답
     */
    private static DiagramCommandResponse schemaCommand(
            String message,
            DiagramData diagramData,
            boolean diagramDelta,
            List<String> removedDiagramNodeIds,
            LineCommandSync lineSync,
            List<Integer> removedLineNumbers,
            boolean rebaseRequired
    ) {
        LineCommandSync safeLineSync = lineSync == null ? LineCommandSync.empty() : lineSync;
        return new DiagramCommandResponse(
                message,
                diagramData,
                diagramDelta,
                copy(removedDiagramNodeIds),
                null,
                null,
                List.of(),
                List.of(),
                safeLineSync.lines(),
                safeLineSync.lineMappings(),
                copy(removedLineNumbers),
                safeLineSync.lineCommands(),
                rebaseRequired
        );
    }

    private static <T> List<T> copy(List<T> values) {
        return values == null ? List.of() : List.copyOf(values);
    }
}
