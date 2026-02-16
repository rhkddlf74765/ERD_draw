package com.example.ERD_generator.relationalModel.repository;

import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SchemaTableRepository extends JpaRepository<SchemaTable, Long> {

    @Query("select t from SchemaTable t " +
            "left join fetch t.schemaColumns " +
            "where t.id = :table_id "+
            "and t.userId = :userId")
    Optional<SchemaTable> findByIdAndUserIdWithColumns(@Param("table_id") Long tableId, @Param("user_id") Long userId);
}
