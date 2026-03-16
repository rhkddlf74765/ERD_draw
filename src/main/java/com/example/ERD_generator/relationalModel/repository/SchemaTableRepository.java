package com.example.ERD_generator.relationalModel.repository;

import com.example.ERD_generator.relationalModel.domain.SchemaColumn;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface SchemaTableRepository extends JpaRepository<SchemaTable, Long> {

    @Query("select t from SchemaTable t " +
            "left join fetch t.schemaColumns " +
            "where t.id = :table_id "+
            "and t.userId = :userId")
    Optional<SchemaTable> findByIdAndUserIdWithColumns(@Param("table_id") Long tableId, @Param("user_id") Long userId);


    /**
     * 특정 사용자가 소유한 테이블의 PK 컬럼들만 DB에서 직접 꺼내온다.
     * @param tableId: 조회할 테이블 ID
     * @param userId: 유저 ID
     * @return 테이블에서 PK로 설정된 {@link SchemaColumn} 객체 리스트
     */
    @Query(
        "SELECT c FROM SchemaTable t "+
        "JOIN t.schemaColumns c "+
        "where t.id = :tableId and t.userId = :userId and c.isPrimaryKey = true"
    )
    List<SchemaColumn> findPrimaryKeysByTableId(@Param("tableId") Long tableId, @Param("userId") Long userId);


    @Query(
        "SELECT DISTINCT t FROM SchemaTable t "+
        "LEFT JOIN fetch t.schemaColumns "+
        "WHERE t.userId = :userId AND t.tableName IN :tableNames"
    )
    Optional<SchemaTable> findByTableNameAndUserIdIn(@Param("tableName") Collection<String> tableName,
                                                   @Param("userId") Long userId);

}
