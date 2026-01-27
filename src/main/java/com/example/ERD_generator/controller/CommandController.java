package com.example.ERD_generator.controller;

import com.example.ERD_generator.applicationLayer.SchemaApplicationService;
import com.example.ERD_generator.applicationLayer.SchemaManager;
import com.example.ERD_generator.application.dto.UserRequestDTO;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.example.ERD_generator.visualizer.VisualizerService;

@RestController
@RequestMapping("/command")
public class CommandController {

    private final SchemaApplicationService schemaApplicationService;

    public CommandController(SchemaApplicationService schemaApplicationService) {
        this.schemaApplicationService = schemaApplicationService;
    }

    @PostMapping
    public void execute(@RequestBody UserRequestDTO requestDto){
        schemaApplicationService.processRequest(requestDto);
    }


}
