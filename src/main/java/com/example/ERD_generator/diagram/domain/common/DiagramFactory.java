package com.example.ERD_generator.diagram.domain.common;

/**
 * 다이어그램 종류에 따라 다른 초기화 방식을 가질 수 있으며 그 종류가 늘어날 수 있으므로
 * 다이어그램을 초기화 한 후 생성하여 반환하는 책임을 가진다.
 * @param <D>
 */
public interface DiagramFactory<D extends WorkSpaceDiagram>{

    D create(Long workspaceId);
}
