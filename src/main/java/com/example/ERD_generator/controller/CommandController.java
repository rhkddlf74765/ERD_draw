package com.example.ERD_generator.controller;

import com.example.ERD_generator.applicationLayer.SchemaApplicationService;
import com.example.ERD_generator.application.dto.requestDTO.UserRequestDTO;
import com.example.ERD_generator.applicationLayer.SqlApplicationService;
import com.example.ERD_generator.sqlService.SqlDialectType;
import org.springframework.web.bind.annotation.*;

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
