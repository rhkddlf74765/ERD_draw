package com.example.ERD_generator.parser.error;

import java.text.ParseException;

/**
 * DSL 한 줄이 문법에 맞지 않을 때 나는 오류다. 노션 "문법 오류 정리"의 오류 ID(예: {@code ATT-06})를 함께 담는다.
 * {@link ParseException}을 상속하므로 기존 {@code throws ParseException} 시그니처와 전역 예외 처리를 그대로 쓴다.
 * 인스턴스는 {@link DslSyntaxErrors}의 팩토리로만 만든다. 오류 ID와 문구를 한곳에서 관리하기 위해서다.
 */
public class DslSyntaxException extends ParseException {

    private final String errorId;

    /**
     * 오류 ID와 메시지로 문법 오류를 만든다.
     *
     * @param errorId 문법 오류 정리의 오류 ID
     * @param message 사용자에게 보여 줄 메시지
     * @param errorOffset 줄 안에서 오류가 난 글자 위치. 렉서 오류만 의미가 있고 파서 오류는 0이다
     */
    DslSyntaxException(String errorId, String message, int errorOffset) {
        super(message, errorOffset);
        this.errorId = errorId;
    }

    /**
     * 문법 오류 정리의 오류 ID를 돌려준다.
     *
     * @return 오류 ID (예: {@code REL-05})
     */
    public String getErrorId() {
        return errorId;
    }

    /**
     * 메시지 앞에 {@code [Line N]}을 붙인 같은 오류를 돌려준다. 오류 ID와 글자 위치는 유지한다.
     *
     * @param lineNumber 화면에 보이는 줄 번호
     * @return 줄 번호가 붙은 새 오류
     */
    public DslSyntaxException withLineNumber(int lineNumber) {
        return new DslSyntaxException(errorId, "[Line " + lineNumber + "] " + getMessage(), getErrorOffset());
    }
}
