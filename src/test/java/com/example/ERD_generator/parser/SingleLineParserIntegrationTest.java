package com.example.ERD_generator.parser;

import com.example.ERD_generator.applicationLayer.LineMappingDAO;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest
@Transactional
public class SingleLineParserIntegrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private LineMappingDAO lineMappingDAO;



}
