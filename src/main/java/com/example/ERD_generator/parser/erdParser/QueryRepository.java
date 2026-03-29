//package com.example.ERD_generator.parser.erdParser;
//
//import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedDTO;
//import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedEntityDTO;
//import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
//import org.springframework.stereotype.Repository;
//
//import java.util.ArrayList;
//import java.util.List;
//
//@Repository
//public class QueryRepository {
//
//    // index = line number
//    private final List<ParsedDTO> history = new ArrayList<>();
//
//    public void save(ParsedDTO dto) {
//        history.add(dto);
//    }
//
//    public boolean existsEntity(String entityName){
//        return history.stream()
//                .filter(dto -> dto instanceof ParsedEntityDTO)
//                .map(dto -> (ParsedEntityDTO) dto)
//                .anyMatch(e -> e.getName().equals(entityName));
//
//    }
//
//    public int getEntityLineNum(String entityName){
//        for (int i = 0; i < history.size(); i++){
//            ParsedDTO dto = history.get(i);
//            if (dto instanceof ParsedEntityDTO && ((ParsedEntityDTO) dto).getName().equals(entityName)){
//                return i;
//            }
//        }
//        throw new IllegalArgumentException("Entity not declared");
//    }
//
//    public List<ParsedDTO> getAll() {
//        return new ArrayList<>(history);
//    }
//
//    // Attribute를 파싱할 때 사용.
//    // 역순환 하면서 가장 최근에 생성된 Entity/Relationship을 찾음
//    // 역순환 과정에서 Relationship을 만나면, 사용자 입력 순서에 어긋났으므로 오류를 발생시킴
//    public int getActiveParentLineNum() {
//        if (history.isEmpty()) return -1;
//
//        // 리스트를 끝에서부터 역순으로 탐색
//        for (int i = history.size() - 1; i >= 0; i--) {
//            ParsedDTO dto = history.get(i);
//
//            // 1. 엔티티/관계를 찾으면 즉시 반환
//            if (dto.getEntryType() == EntryType.ENTITY || dto.getEntryType() == EntryType.RELATIONSHIP) {
//                return i;
//            }
//            // ATTRIBUTE 타입은 부모를 찾는 과정에서 무시하고 계속 위로 올라감
//        }
//        return -1;
//    }
//}
