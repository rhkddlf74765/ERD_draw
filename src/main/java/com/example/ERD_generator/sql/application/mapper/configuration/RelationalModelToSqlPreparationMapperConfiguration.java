package com.example.ERD_generator.sql.application.mapper.configuration;

import com.example.ERD_generator.relationalModel.snapshot.constraint.TableConstraintSnapshot;
import com.example.ERD_generator.sql.application.mapper.RelationalModelToSqlPreparationMapper;
import com.example.ERD_generator.sql.application.mapper.constraint.ForeignKeyPreparationMapper;
import com.example.ERD_generator.sql.application.mapper.constraint.PrimaryKeyPreparationMapper;
import com.example.ERD_generator.sql.application.mapper.constraint.TableConstraintPreparationMapper;
import com.example.ERD_generator.sql.application.mapper.constraint.UniquePreparationMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration(proxyBeanMethods = false)
public class RelationalModelToSqlPreparationMapperConfiguration {

    @Bean
    public PrimaryKeyPreparationMapper primaryKeyPreparationMapper() {
        return new PrimaryKeyPreparationMapper();
    }

    @Bean
    public UniquePreparationMapper uniquePreparationMapper() {
        return new UniquePreparationMapper();
    }

    @Bean
    public ForeignKeyPreparationMapper foreignKeyPreparationMapper() {
        return new ForeignKeyPreparationMapper();
    }

    @Bean
    public RelationalModelToSqlPreparationMapper
    relationalModelToSqlPreparationMapper(
            List<TableConstraintPreparationMapper<
                                            ? extends TableConstraintSnapshot>> mappers
    ) {
        return new RelationalModelToSqlPreparationMapper(
                mappers
        );
    }
}
