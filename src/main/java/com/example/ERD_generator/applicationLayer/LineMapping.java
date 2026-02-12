package com.example.ERD_generator.applicationLayer;

import jakarta.persistence.*;

public class LineMapping {

    private Long id;

    private Long userId;

    private int lineNumber;

    private Long elementId;

    public LineMapping() {}

    public LineMapping(Long userId, int lineNumber, Long elementId) {
        this.userId = userId;
        this.lineNumber = lineNumber;
        this.elementId = elementId;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public int getLineNumber() {
        return lineNumber;
    }

    public void setLineNumber(int lineNumber) {
        this.lineNumber = lineNumber;
    }

    public Long getElementId() {
        return elementId;
    }

    public void setElementId(Long elementId) {
        this.elementId = elementId;
    }
}
