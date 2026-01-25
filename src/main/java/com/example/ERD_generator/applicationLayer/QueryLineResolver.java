package com.example.ERD_generator.applicationLayer;

import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Repository
public class QueryLineResolver {

    // index = line number, value = id
    private final List<UUID> lineToIdMap = new ArrayList<>();

    // lineNumber로 UUID 조회
    public UUID resolve(int lineNumber){
        validateLine(lineNumber);
        return lineToIdMap.get(lineNumber);
    }

    // 새 줄 추가
    public void add(UUID id){
        lineToIdMap.add(id);
    }

    // 줄 삭제
    public void delete(int lineNumber){
        validateLine(lineNumber);
        lineToIdMap.remove(lineNumber);
    }

    public void replace(int lineNumber, UUID newId){
        validateLine(lineNumber);
        lineToIdMap.set(lineNumber, newId);
    }

    private void validateLine(int lineNumber){
        if (lineNumber < 0 || lineNumber >= lineToIdMap.size()){
            throw new IllegalArgumentException("Invalid line number: " + lineNumber);
        }
    }
}
