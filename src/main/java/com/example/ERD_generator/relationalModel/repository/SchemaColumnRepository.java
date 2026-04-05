package com.example.ERD_generator.relationalModel.repository;

import com.example.ERD_generator.relationalModel.domain.column.SchemaColumn;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SchemaColumnRepository extends JpaRepository<SchemaColumn, Long> {

}
