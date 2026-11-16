package com.example.ERD_generator.diagram.domain.relational.view;

import com.example.ERD_generator.diagram.domain.common.view.DiagramNodeStyleView;

import java.util.List;

public record RelationalTableNodeView(
        String id,
        String name,
        double x,
        double y,
        String type,
        DiagramNodeStyleView style,
        List<RelationalColumnItemView> columns
) {

    public RelationalTableNodeView {
        columns = List.copyOf(columns);
    }
}
