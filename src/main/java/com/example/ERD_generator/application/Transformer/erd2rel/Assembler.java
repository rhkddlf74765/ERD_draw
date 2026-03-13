package com.example.ERD_generator.application.Transformer.erd2rel;

public interface Assembler <I, S>{
    S assemble(I input);
}
