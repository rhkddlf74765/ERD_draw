package com.example.ERD_generator.diagram;

import com.example.ERD_generator.diagram.domain.DiagramEdge;
import com.example.ERD_generator.diagram.domain.DiagramEdgeSource;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * DiagramEdgeSource 목록을 DiagramEdge 엔티티/값으로 변환하는 factory이다.
 * <p>
 * edge 연결 정보 계산은 상위 변환 계층에 맡기고, diagram 계층에서는 전달받은 source를
 * 실제 edge 객체로 만드는 책임만 갖게 하기 위해 존재한다.
 */
@Component
public class ErdDiagramEdgeFactory {

    /**
     * edge source 목록을 diagram edge 목록으로 변환한다.
     */
    public List<DiagramEdge> create(List<DiagramEdgeSource> sources) {
        if (sources == null || sources.isEmpty()) {
            return List.of();
        }

        return sources.stream()
                .map(source -> new DiagramEdge(
                        source.fromNodeId(),
                        source.toNodeId(),
                        source.fromField(),
                        source.toField(),
                        source.label(),
                        source.type()
                ))
                .toList();
    }
}
