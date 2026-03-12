package com.dongho.llmservice.service;

import com.dongho.llmservice.client.AiEngineClient;
import com.dongho.llmservice.dto.ChatRequest;
import com.dongho.llmservice.dto.InvokeRequest;
import com.dongho.llmservice.model.MessageItem;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChatFacade {

    private final AiEngineClient aiEngineClient;
    private final ConversationService conversationService;
    private final SummarizationService summarizationService;
    private final FileService fileService;
    private final ObjectMapper mapper;

    private static final List<String> CODE_KEYWORDS = List.of(
            "코드", "에러", "버그", "수정", "리팩토링", "리뷰",
            "구현", "메서드", "클래스", "컴파일", "실행", "테스트",
            "이 부분", "아까", "위에", "해당 코드", "디버깅", "예외"
    );

    public Flux<ServerSentEvent<String>> chat(ChatRequest request) {
        String sessionId = resolveSessionId(request.getSessionId());

        return buildQuery(request)
                .zipWith(prepareContext(sessionId))
                .flatMapMany(tuple ->
                        streamAndSave(sessionId, tuple.getT1(), tuple.getT2()));
    }

    private String resolveSessionId(String sessionId) {
        return (sessionId == null || sessionId.isBlank())
                ? UUID.randomUUID().toString()
                : sessionId;
    }

    private Flux<ServerSentEvent<String>> streamAndSave(String sessionId, String query, ConversationContext context) {
        InvokeRequest invokeRequest = buildInvokeRequest(sessionId, query, context);
        MessageItem userMessage = MessageItem.builder().role("user").content(query).build();
        List<String> chunks = Collections.synchronizedList(new ArrayList<>());

        // 첫 이벤트로 sessionId 전달
        ServerSentEvent<String> sessionEvent = ServerSentEvent.<String>builder()
                .event("session")
                .data("{\"sessionId\":\"" + sessionId + "\"}")
                .build();

        Flux<ServerSentEvent<String>> contentFlux = aiEngineClient.stream(invokeRequest)
                .doOnNext(sse -> collectChunk(sse.data(), chunks))
                .doFinally(signal -> afterStream(sessionId, userMessage, chunks, context));

        return Flux.concat(Flux.just(sessionEvent), contentFlux);
    }

    private void collectChunk(String data, List<String> chunks) {
        if (data == null || data.isBlank()) return;
        String content = extractContent(data);
        if (!content.isBlank()) chunks.add(content);
    }

    // stream 완료 후 비동기 저장
    private void afterStream(String sessionId,
                             MessageItem userMessage,
                             List<String> chunks,
                             ConversationContext context) {
        String fullResponse = String.join("", chunks);
        MessageItem assistantMessage = MessageItem.builder()
                .role("assistant")
                .content(fullResponse)
                .build();

        Mono<Void> saveMessages = conversationService.addMessage(sessionId, userMessage)
                .then(conversationService.addMessage(sessionId, assistantMessage));

        Mono<Void> maybeSummarize = conversationService.needsSummary(sessionId)
                .flatMap(needs -> needs
                        ? summarizationService.summarizeAndSave(sessionId, context.history(), context.summary())
                        .then(conversationService.trimHistory(sessionId))
                        : Mono.empty());

        Mono<Void> maybeSnapshot = extractCodeBlock(fullResponse)
                .flatMap(code -> conversationService.saveSnapshot(sessionId, code))
                .switchIfEmpty(Mono.empty());

        saveMessages
                .then(maybeSummarize)
                .then(maybeSnapshot)
                .subscribe(
                        null,
                        err -> log.error("[ChatFacade] 후처리 실패 | sessionId={}", sessionId, err)
                );
    }

    // 파일이 있으면 내용 합치기
    private Mono<String> buildQuery(ChatRequest request) {
        if (request.getFilePath() == null || request.getFilePath().isBlank()) {
            return Mono.just(request.getQuery());
        }
        return fileService.readFile(request.getFilePath())
                .map(content -> request.getQuery() + "\n\n```\n" + content + "\n```");
    }

    // 히스토리, 요약본, 스냅샷 한번에 조회
    private Mono<ConversationContext> prepareContext(String sessionId) {
        return Mono.zip(
                conversationService.getHistory(sessionId),
                conversationService.getSummary(sessionId).defaultIfEmpty(""),
                conversationService.getSnapshot(sessionId).defaultIfEmpty("")
        ).map(tuple -> new ConversationContext(tuple.getT1(), tuple.getT2(), tuple.getT3()));
    }

    // Spring이 판단: 코드가 필요한 질문인가?
    private boolean needsCodeContext(String query, List<MessageItem> history) {
        String lower = query.toLowerCase();

        if (CODE_KEYWORDS.stream().anyMatch(lower::contains)) {
            return true;
        }

        // 직전 assistant 응답에 코드 블럭이 있으면 후속 질문은 코드 관련일 가능성 높음
        if (!history.isEmpty()) {
            MessageItem lastAssistant = null;
            for (int i = history.size() - 1; i >= 0; i--) {
                if ("assistant".equals(history.get(i).getRole())) {
                    lastAssistant = history.get(i);
                    break;
                }
            }
            if (lastAssistant != null
                    && lastAssistant.getContent().contains("```")) {
                return true;
            }
        }
        return false;
    }

    private InvokeRequest buildInvokeRequest(String sessionId, String query,
                                             ConversationContext context) {

        // 코드가 필요한 질문일 때만 snapshot을 넣어줌
        String codeSnapshot = "";
        if (!context.snapshot().isBlank()
                && needsCodeContext(query, context.history())) {
            codeSnapshot = context.snapshot();
            log.info("[ChatFacade] 코드 스냅샷 포함 | sessionId = {}", sessionId);
        }

        return InvokeRequest.builder()
                .query(query)
                .sessionId(sessionId)
                .history(context.history())
                .summary(context.summary())
                .codeSnapshot(codeSnapshot)
                .build();
    }

    private String extractContent(String data) {
        try {
            JsonNode node = mapper.readTree(data);
            JsonNode content = node.get("content");
            return (content != null && !content.isNull()) ? content.asText() : "";
        } catch (Exception err) {
            return "";
        }
    }

    private Mono<String> extractCodeBlock(String response) {
        List<String> codeBlocks = new ArrayList<>();
        int start = 0;

        while ((start = response.indexOf("```", start)) != -1) {
            int end = response.indexOf("```", start + 3);
            if (end == -1) break;

            codeBlocks.add(response.substring(start, end + 3));
            start = end + 3;
        }

        if (codeBlocks.isEmpty()) return Mono.empty();
        return Mono.just(String.join("\n\n", codeBlocks));
    }

    private record ConversationContext(
            List<MessageItem> history,
            String summary,
            String snapshot
    ) {
    }
}
