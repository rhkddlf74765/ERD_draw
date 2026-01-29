package com.example.ERD_generator.controller;

import com.example.ERD_generator.application.dto.requestDTO.UserRequestDTO;
import com.example.ERD_generator.applicationLayer.SchemaApplicationService;
import org.springframework.stereotype.Component;

@Component
public class TestController {
    private final SchemaApplicationService schemaApplicationService;

    public TestController(SchemaApplicationService schemaApplicationService) {
        this.schemaApplicationService = schemaApplicationService;
    }

    public void execute( UserRequestDTO requestDto){
        schemaApplicationService.processRequest(requestDto);
    }
}
