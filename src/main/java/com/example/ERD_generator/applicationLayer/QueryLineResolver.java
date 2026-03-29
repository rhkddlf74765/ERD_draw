package com.example.ERD_generator.applicationLayer;

import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import com.example.ERD_generator.security.SecurityUtil;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Line number에 대응되는 객체의 ID를 반환한다.
 */
@Service
@RequiredArgsConstructor
public class QueryLineResolver {

    private final LineMappingDAO lineMappingDAO;


    // lineNumber로 element id 반환
    public Long resolve(int lineNumber){
        Long userId = SecurityUtil.getCurrentUserId();

        return lineMappingDAO.resolve(userId, lineNumber)
                .orElseThrow(() -> new IllegalArgumentException("해당 라인에 매핑된 데이터가 없음"));
    }

    /*
        사용자가 입력한 내용을 바탕으로 마지막 줄에 새로운 매핑을 자동으로 추가
     */
    @Transactional
    public int autoSave(Long elementId, EntryType entryType){
        Long userId = SecurityUtil.getCurrentUserId();

        // 현재 유저의 마지막 라인 번호를 조회하여 +1 위치에 저장
        int lastLine = lineMappingDAO.getLastLineNumber(userId);
        int nextLine = lastLine + 1;

        lineMappingDAO.insert(userId, nextLine, elementId, entryType);
        return nextLine;
    }

    public Long getParentIdByCurrentAttributeLine(int attributeLine, EntryType entryType) {
        Long userId = SecurityUtil.getCurrentUserId();

        int parentLineNum = lineMappingDAO.findNearestParentLine(userId, attributeLine, entryType)
                .orElseThrow(() -> new IllegalArgumentException(
                        String.format("[%s] %d번 라인 위에 선언된 부모 객체가 없습니다.",
                                entryType, attributeLine)
                ));
        return resolve(parentLineNum);
    }

    /*
        특정 라인 번호에 삽입
        기존 데이터들을 한 칸씩 뒤로 밀어냄
     */
    @Transactional
    public void insertAt(int lineNumber, Long elementId, EntryType entryType){

        Long userId = SecurityUtil.getCurrentUserId();

        // lineNumber부터 그 뒤의 라인들을 모두 +1 처리 (번호 밀어내기)
        lineMappingDAO.incrementLineNumbers(userId, lineNumber);

        // 비어있는 해당 위치에 새로운 매핑 정보 저장
        lineMappingDAO.insert(userId, lineNumber, elementId, entryType);
    }

    /*
        특정 라인의 매핑 정보 수정
     */
    @Transactional
    public void updateMapping(int lineNumber, Long newElementId) {
        Long userId = SecurityUtil.getCurrentUserId();
        lineMappingDAO.updateElementId(userId, lineNumber, newElementId);
    }

    /*
        특정 라인을 삭제하고 뒤의 라인들을 전부 앞으로 하나씩 당김
     */
    @Transactional
    public void delete(int lineNumber){

        Long userId = SecurityUtil.getCurrentUserId();

        // 해당 라인의 매핑 데이터 삭제
        lineMappingDAO.deleteByLine(userId, lineNumber);

        // 뒤에 있는 라인 번호들을 -1 처리 (번호 당기기)
        lineMappingDAO.decrementLineNumbers(userId, lineNumber);
    }

    @Transactional
    public void clear(){

        Long userId = SecurityUtil.getCurrentUserId();

        lineMappingDAO.clearAll(userId);
    }
}
