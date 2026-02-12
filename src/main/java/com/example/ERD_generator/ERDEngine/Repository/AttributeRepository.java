package com.example.ERD_generator.ERDEngine.Repository;

import com.example.ERD_generator.ERDEngine.Domain.Attribute;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AttributeRepository extends JpaRepository<Attribute, Long> {

    // 해당 userId를 가지는 모든 attribute를 조회
    List<Attribute> findAllByUserId(Long userId);
}
