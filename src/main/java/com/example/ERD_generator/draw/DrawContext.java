package com.example.ERD_generator.draw;

import com.example.ERD_generator.applicationLayer.Visualizer;

public class DrawContext {
    private DrawStrategy strategy;
    private final Visualizer visualizer;

    public DrawContext(DrawStrategy strategy, Visualizer visualizer) {
        this.strategy = strategy;
        this.visualizer = visualizer;
    }

    public void setStrategy(DrawStrategy strategy) {
        this.strategy = strategy;
    }

    public void execute() {
        strategy.draw(this);
    }
}
