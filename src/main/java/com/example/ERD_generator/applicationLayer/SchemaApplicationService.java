package com.example.ERD_generator.applicationLayer;

import com.example.ERD_generator.application.dto.requestDTO.UserRequestDTO;
import com.example.ERD_generator.application.dto.requestDTO.classifier.ExecutionPolicy;
import com.example.ERD_generator.application.dto.responseDTO.SqlResponseDTO;
import com.example.ERD_generator.sqlService.SqlDialect;
import com.example.ERD_generator.sqlService.SqlDialectFactory;
import com.example.ERD_generator.sqlService.SqlDialectType;
import org.springframework.stereotype.Component;

@Component
public class SchemaApplicationService {
    private final SchemaManager schemaManager;
    private final Visualizer visualizer;

    public SchemaApplicationService(SchemaManager schemaManager, Visualizer visualizer) {
        this.schemaManager = schemaManager;
        this.visualizer = visualizer;
    }

    public void processRequest(UserRequestDTO userRequestDTO) {
        if (userRequestDTO.getExecutionPolicy() == ExecutionPolicy.DEFERRED){
            schemaManager.addToQueue(userRequestDTO.getParsedDTO());
            return;
        }

        schemaManager.executeInternalLogic(userRequestDTO.getParsedDTO(), userRequestDTO.getAction(), userRequestDTO.getLineNumber());
//        visualizer.visualize(userRequestDTO.getDisplayMode());
    }

}
