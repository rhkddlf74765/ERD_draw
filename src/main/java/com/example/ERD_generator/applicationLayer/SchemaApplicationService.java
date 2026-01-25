package com.example.ERD_generator.applicationLayer;

import com.example.ERD_generator.application.dto.UserRequestDTO;
import com.example.ERD_generator.application.dto.classifier.ExecutionPolicy;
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

        schemaManager.executeInternalLogic(userRequestDTO.getParsedDTO());
//        visualizer.visualize(userRequestDTO.getDisplayMode());
    }
}
