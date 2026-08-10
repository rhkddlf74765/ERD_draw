package com.example.ERD_generator.diagram.config;

import com.example.ERD_generator.diagram.domain.erd.style.ErdNodeStylePolicy;
import com.example.ERD_generator.diagram.domain.relational.style.RelationalNodeStylePolicy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DiagramPolicyConfig {

    @Bean
    public ErdNodeStylePolicy erdNodeStylePolicy() {
        return new ErdNodeStylePolicy();
    }

    @Bean
    public RelationalNodeStylePolicy relationalNodeStylePolicy() {
        return new RelationalNodeStylePolicy();
    }

}
