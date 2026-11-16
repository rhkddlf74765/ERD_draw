package com.example.ERD_generator.diagram.application.service.projection;

public record RelationalDiagramForeignKeyRow(
        Long ownerTableId,
        Long referencedTableId,
        String groupName
) {
}
