package com.example.ERD_generator.parser.error;

/**
 * DSL 문법 오류를 만드는 팩토리다. 메서드 하나가 노션 "문법 오류 정리"의 오류 ID 하나에 대응한다.
 * 메시지 형식(문법 오류 정리 1절): 문제가 되는 단어가 있으면 {@code 'X': 이유}, 빠졌으면 {@code X is missing}.
 * 화면과 문서가 영어이므로 메시지는 영어로 쓴다.
 * 줄 번호는 여기서 붙이지 않고 파서가 {@link DslSyntaxException#withLineNumber(int)}로 붙인다.
 * 아직 옮기지 않은 오류는 파서에 예전 문구로 남아 있다.
 */
public final class DslSyntaxErrors {

    /**
     * 정적 팩토리만 제공하므로 인스턴스를 만들지 않는다.
     */
    private DslSyntaxErrors() {
    }

    /**
     * LEX-01: 쓸 수 없는 문자가 있다.
     *
     * @param letter 문제가 된 문자
     * @param offset 줄 안에서 그 문자의 위치
     * @return 문법 오류
     */
    public static DslSyntaxException unrecognizedLetter(char letter, int offset) {
        return new DslSyntaxException("LEX-01", "'" + letter + "': this character is not allowed", offset);
    }

    /**
     * ENT-01: Entity 키워드 뒤에 이름이 없다.
     *
     * @return 문법 오류
     */
    public static DslSyntaxException missingEntityName() {
        return of("ENT-01", "Entity name is missing");
    }

    /**
     * ENT-02: 엔티티 이름 뒤에 단어가 더 있다.
     *
     * @param word 이름 뒤에 온 첫 단어
     * @return 문법 오류
     */
    public static DslSyntaxException extraAfterEntityName(String word) {
        return of("ENT-02", "'" + word + "': an Entity line must end after the name");
    }

    /**
     * ATT-01: 속성 이름 뒤에 데이터 타입이 없다.
     *
     * @param attributeName 속성 이름. 복합 속성의 하위 속성이면 {@code 부모.자식}
     * @return 문법 오류
     */
    public static DslSyntaxException missingDataType(String attributeName) {
        return of("ATT-01", "Data type is missing for attribute '" + attributeName + "'");
    }

    /**
     * ATT-02: 데이터 타입 자리의 단어가 지원하는 타입이 아니다.
     * 키워드 오타(예: {@code ENtity A})도 첫 단어를 속성 이름으로 읽어 여기에 해당하므로, 무엇을 속성 이름으로 읽었는지 함께 보여 준다.
     *
     * @param word 타입 자리에 온 단어
     * @param attributeName 속성 이름으로 읽은 단어
     * @return 문법 오류
     */
    public static DslSyntaxException unsupportedDataType(String word, String attributeName) {
        return of("ATT-02", "'" + word + "': read as the data type of attribute '" + attributeName + "', but it is not a supported data type");
    }

    /**
     * ATT-06: COMPOSITE 선언의 이름 뒤에 단어가 더 있다.
     *
     * @param word 이름 뒤에 온 첫 단어
     * @return 문법 오류
     */
    public static DslSyntaxException extraAfterCompositeName(String word) {
        return of("ATT-06", "'" + word + "': a COMPOSITE line must end after the name");
    }

    /**
     * CON-01: 제약조건 자리의 단어가 지원하는 제약조건이 아니다. {@code NOT NUL}의 {@code NUL}도 여기에 해당한다.
     *
     * @param word 제약조건 자리에 온 단어
     * @return 문법 오류
     */
    public static DslSyntaxException unsupportedConstraint(String word) {
        return of("CON-01", "'" + word + "': not a supported constraint");
    }

    /**
     * CON-02: NOT 뒤에서 줄이 끝나 NULL이 없다.
     *
     * @return 문법 오류
     */
    public static DslSyntaxException missingNullAfterNot() {
        return of("CON-02", "NULL is missing after NOT");
    }

    /**
     * DEF-01: DEFAULT 뒤에 기본값이 없다.
     *
     * @return 문법 오류
     */
    public static DslSyntaxException missingDefaultValue() {
        return of("DEF-01", "Default value is missing after DEFAULT");
    }

    /**
     * REL-05: 카디널리티 자리의 단어가 ONE·MANY가 아니다.
     *
     * @param word 카디널리티 자리에 온 단어
     * @return 문법 오류
     */
    public static DslSyntaxException invalidCardinality(String word) {
        return of("REL-05", "'" + word + "': cardinality must be ONE or MANY");
    }

    /**
     * REL-06: 참여 엔티티의 카디널리티가 없다.
     *
     * @param entityName 참여 엔티티 이름
     * @return 문법 오류
     */
    public static DslSyntaxException missingCardinality(String entityName) {
        return of("REL-06", "Cardinality (ONE or MANY) is missing for participant '" + entityName + "'");
    }

    /**
     * REL-07: 참여 방식 자리의 단어가 TOTAL·PARTIAL이 아니다.
     *
     * @param word 참여 방식 자리에 온 단어
     * @return 문법 오류
     */
    public static DslSyntaxException invalidParticipation(String word) {
        return of("REL-07", "'" + word + "': participation must be TOTAL or PARTIAL");
    }

    /**
     * REL-08: 참여 엔티티의 참여 방식이 없다.
     *
     * @param entityName 참여 엔티티 이름
     * @return 문법 오류
     */
    public static DslSyntaxException missingParticipation(String entityName) {
        return of("REL-08", "Participation (TOTAL or PARTIAL) is missing for participant '" + entityName + "'");
    }

    /**
     * REL-14: 마지막 참여 엔티티 뒤에 단어가 더 있다.
     *
     * @param word 마지막 {@code ]} 뒤에 온 첫 단어
     * @return 문법 오류
     */
    public static DslSyntaxException extraAfterRelationship(String word) {
        return of("REL-14", "'" + word + "': a Relation line must end with the ']' of the last participant");
    }

    /**
     * REL-15: 예약 기호 {@code +}로 참여 엔티티를 이었다. 지금은 {@code --}만 쓰고 {@code +}는 확장을 위해 남겨 둔다.
     *
     * @return 문법 오류
     */
    public static DslSyntaxException reservedPlus() {
        return of("REL-15", "'+': participants can only be joined with '--'");
    }

    /**
     * 글자 위치가 의미 없는 파서 오류를 만든다.
     *
     * @param errorId 오류 ID
     * @param message 메시지
     * @return 문법 오류
     */
    private static DslSyntaxException of(String errorId, String message) {
        return new DslSyntaxException(errorId, message, 0);
    }
}
