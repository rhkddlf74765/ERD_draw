package com.example.ERD_generator.feedback.application.port.in;

/**
 * 저장된 의견을 운영자에게 알리는 입력 포트. 의견 저장 이벤트를 받는 어댑터가 부른다.
 */
public interface NotifyFeedbackUseCase {

    /**
     * 의견의 알림 메일을 보내고 알린 시각을 기록한다. 보내지 못하면 알린 시각을 비워 두고 다시 보내지 않는다.
     *
     * @param feedbackId 저장한 의견의 번호
     */
    void notifyOperator(Long feedbackId);
}
