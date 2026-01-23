package com.example.ERD_generator.Command;

import com.example.ERD_generator.application.dto.UserRequestDTO;
import com.example.ERD_generator.application.dto.classifier.ExecutionPolicy;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.example.ERD_generator.visualizer.VisualizerService;

@RestController
@RequestMapping("/command")
public class CommandController {

    private final CommandService commandService;
    private final VisualizerService visualizerService;

    public CommandController(CommandService commandService, VisualizerService visualizerService) {
        this.commandService = commandService;
        this.visualizerService = visualizerService;
    }

    @PostMapping
    public void execute(@RequestBody UserRequestDTO requestDto){
        if (requestDto.getExecutionPolicy().equals(ExecutionPolicy.IMMEDIATE)){
            commandService.execute(requestDto.getCommand());
        }
        else {
            commandService.addToQueue(requestDto.getCommand());
        }
//        visualizeFactory.get(requestDto.getDisplayMode());

    }
}
