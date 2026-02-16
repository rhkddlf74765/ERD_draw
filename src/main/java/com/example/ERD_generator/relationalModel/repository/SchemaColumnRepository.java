package com.example.ERD_generator.relationalModel.repository;

import com.example.ERD_generator.relationalModel.domain.SchemaColumn;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SchemaColumnRepository extends JpaRepository<SchemaColumn, Long> {

    Optional<SchemaColumn> findByIdAndUserId(Long colId, Long userId);
}
