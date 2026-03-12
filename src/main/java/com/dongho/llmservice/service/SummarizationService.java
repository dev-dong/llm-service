package com.dongho.llmservice.service;

import com.dongho.llmservice.client.AiEngineClient;
import com.dongho.llmservice.model.MessageItem;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class SummarizationService {

    private final AiEngineClient aiEngineClient;
    private final ConversationService conversationService;

    public Mono<String> summarizeAndSave(String sessionId,
                                         List<MessageItem> history,
                                         String currentSummary) {
        return aiEngineClient.summarize(history, currentSummary)
                .flatMap(newSummary -> conversationService.saveSummary(sessionId, newSummary)
                        .thenReturn(newSummary))
                .doOnSuccess(summary -> log.info("[SummarizationService] 요약 완료 | sessionId={}", sessionId))
                .doOnError(e -> log.error("[SummarizationService] 요약 실패 | sessionId={}", sessionId, e));
    }
}
