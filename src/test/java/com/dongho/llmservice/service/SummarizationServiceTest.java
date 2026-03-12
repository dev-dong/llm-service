package com.dongho.llmservice.service;

import com.dongho.llmservice.model.MessageItem;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

@SpringBootTest
class SummarizationServiceTest {

    @Autowired
    private SummarizationService summarizationService;

    @Autowired
    private ConversationService conversationService;

    @Test
    void summary_create_save_test() {
        String sessionId = "test-session";

        List<MessageItem> history = List.of(
                MessageItem.builder()
                        .role("user")
                        .content("Java에서 싱글톤 패턴 구현해줘")
                        .build(),
                MessageItem.builder()
                        .role("assistant")
                        .content("싱글톤 패턴은 인스턴스를 하나만 생성하는 디자인 패턴입니다.")
                        .build()
        );

        String summary = summarizationService
                .summarizeAndSave(sessionId, history, "")
                .block();
        System.out.println("요약 결과: " + summary);
        String summaryResult = conversationService.getSummary(sessionId).block();
        System.out.println("Redis 저장 확인: " + summaryResult);
    }
}