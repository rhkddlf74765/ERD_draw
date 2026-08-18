package com.example.ERD_generator.relationalModel.transitional.configuration;

import com.example.ERD_generator.relationalModel.transitional.mapper.RelationalModelStateMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RelationalModelStateMapperConfiguration {
    @Bean
    public RelationalModelStateMapper relationalModelStateMapper() {
        return new RelationalModelStateMapper();
    }
}
