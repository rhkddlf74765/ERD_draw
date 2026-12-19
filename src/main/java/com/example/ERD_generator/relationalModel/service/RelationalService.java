package com.example.ERD_generator.relationalModel.service;

import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import com.example.ERD_generator.relationalModel.repository.SchemaTableRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RelationalService {

    private final SchemaTableRepository tableRepository;

    /**
     * 주어진 작업 공간에 빈 테이블을 만들어 저장한다.
     *
     * @param tableName   테이블 이름
     * @param workspaceId 테이블을 둘 작업 공간 id
     * @return 저장된 테이블
     */
    @Transactional
    public SchemaTable createTable(String tableName, Long workspaceId) {
        SchemaTable schemaTable = new SchemaTable(tableName, workspaceId);

        return tableRepository.save(schemaTable);
    }
}
