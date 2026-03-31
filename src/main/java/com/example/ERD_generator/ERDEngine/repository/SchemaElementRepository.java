package com.example.ERD_generator.ERDEngine.repository;


import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SchemaElementRepository extends JpaRepository<SchemaElement, Long> {

    Optional<SchemaElement> findByIdAndUserId(Long id, Long userId);
    Optional<SchemaElement> findByNameAndUserId(String name, Long userId);
}
