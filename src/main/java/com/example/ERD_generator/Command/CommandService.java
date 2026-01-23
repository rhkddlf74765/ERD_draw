package com.example.ERD_generator.Command;

import com.example.ERD_generator.application.dto.ParsedDTO.ParsedDTO;

public class CommandService {
    private final CommandExecutor executor;

    public CommandService(CommandExecutor executor) {
        this.executor = executor;
    }

    public void execute(ParsedDTO dto){
        executor.execute(dto);
    }

    public void addToQueue(ParsedDTO dto){

    }
}
