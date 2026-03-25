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

    @Query(
        "SELECT DISTINCT t FROM SchemaTable t "+
        "LEFT JOIN fetch t.columns "+
        "WHERE t.userId = :userId AND t.tableName IN :tableNames"
    )
    List<SchemaTable> findByTableNameAndUserIdIn(@Param("tableNames") Collection<String> tableNames,
                                                   @Param("userId") Long userId);

    /**
     * 특정 사용자의 테이블을 조회할 때 컬럼 정보를 함께 페치 조인으로 가져옵니다.
     */
    @Query("select t from SchemaTable t " +
            "left join fetch t.columns " +
            "where t.id = :tableId " +
            "and t.userId = :userId")
    Optional<SchemaTable> findByIdAndUserIdWithColumns(@Param("tableId") Long tableId, @Param("userId") Long userId);

    /**
     * [수정 핵심] PK 컬럼들을 조회합니다.
     * 이제 PK 정보는 SchemaColumn에 있지 않고 ConstraintBundle의 types에 PRIMARY_KEY가 포함된 컬럼들입니다.
     */
    @Query("SELECT cc.column FROM SchemaTable t " +
            "JOIN t.constraintBundles tb " +
            "JOIN tb.types tt " +
            "JOIN tb.constraintColumns cc " +
            "WHERE t.id = :tableId AND t.userId = :userId AND tt = com.example.ERD_generator.common.type.ConstraintType.PRIMARY_KEY")
    List<SchemaColumn> findPrimaryKeysByTableId(@Param("tableId") Long tableId, @Param("userId") Long userId);

    /**
     * 특정 사용자의 모든 테이블과 그 제약 조건 번들들을 함께 가져옵니다.
     */
    @Query("SELECT DISTINCT t FROM SchemaTable t " +
            "LEFT JOIN FETCH t.constraintBundles tb " +
            "LEFT JOIN FETCH tb.types " +
            "WHERE t.userId = :userId")
    List<SchemaTable> findAllByUserIdWithBundles(@Param("userId") Long userId);

}
