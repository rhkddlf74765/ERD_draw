package com.example.ERD_generator.applicationLayer;

import java.util.List;

public sealed interface SchemaCommandResult
        permits SchemaCommandResult.BlankLineInserted,
                SchemaCommandResult.LineCreated,
                SchemaCommandResult.LineUpdated,
                SchemaCommandResult.LineDeleted {

    String message();

    default boolean syncDiagram() {
        return true;
    }

    default boolean rebaseRequired() {
        return false;
    }

    record BlankLineInserted(
            List<String> changedLineIds
    ) implements SchemaCommandResult {

        @Override
        public String message() {
            return "Blank Line inserted";
        }

        @Override
        public boolean syncDiagram() {
            return false;
        }
    }

    record LineCreated(
            List<String> lineIdsToSync,
            List<Long> elementIdsToUpsert
    ) implements SchemaCommandResult {

        @Override
        public String message() {
            return "line created and next line is inserted";
        }
    }

    record LineUpdated(
            List<String> lineIdsToSync,
            List<Long> elementIdsToUpsert,
            List<Long> elementIdsToRemove
    ) implements SchemaCommandResult {

        @Override
        public String message() {
            return "line updated";
        }
    }

    record LineDeleted(
            List<Integer> removedLineNumbers,
            List<String> removedLineIds,
            List<Long> removedElementIds
    ) implements SchemaCommandResult {

        @Override
        public String message() {
            return "line deleted";
        }
    }
}
