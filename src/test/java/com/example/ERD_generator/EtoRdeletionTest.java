package com.example.ERD_generator;

import com.example.ERD_generator.ERDEngine.Repository.SchemaElementRepository;
import com.example.ERD_generator.applicationLayer.QueryLineResolver;
import com.example.ERD_generator.applicationLayer.SchemaManager;
import com.example.ERD_generator.parser.ParserExecutor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
public class EtoRdeletionTest {

    @Autowired private SchemaManager schemaManager;
    @Autowired private SchemaElementRepository repository;
    @Autowired private QueryLineResolver lineResolver;
    private ParserExecutor parserExecutor;

}
