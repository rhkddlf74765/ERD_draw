package com.example.ERD_generator.diagram.config;

import com.example.ERD_generator.diagram.domain.common.layout.DiagramLayoutStrategy;
import com.example.ERD_generator.diagram.domain.common.layout.strategy.GridLayoutStrategy;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DiagramLayoutConfiguration {

    @Bean
    @Qualifier("erdDefaultLayoutStrategy")
    public DiagramLayoutStrategy erdDefaultLayoutStrategy() {
        return new GridLayoutStrategy();
    }

}
