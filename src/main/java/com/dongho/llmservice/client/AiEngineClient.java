package com.dongho.llmservice.client;

import com.dongho.llmservice.dto.InvokeRequest;
import com.dongho.llmservice.model.MessageItem;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class AiEngineClient {

    private final WebClient aiEngineWebClient;

    public Flux<ServerSentEvent<String>> stream(InvokeRequest request) {
        return aiEngineWebClient.post()
                .uri("/api/v1/chat/stream")
                .bodyValue(request)
                .retrieve()
                .bodyToFlux(new ParameterizedTypeReference<ServerSentEvent<String>>() {
                })
                .doOnError(err -> log.error("[AiEngineClient] 스트리밍 실패: {}", err.getMessage()));
    }

    public Mono<String> summarize(List<MessageItem> history, String currentSummary) {
        return aiEngineWebClient.post()
                .uri("/api/v1/chat/summarize")
                .bodyValue(Map.of(
                        "history", history,
                        "current_summary", currentSummary
                ))
                .retrieve()
                .bodyToMono(Map.class)
                .map(res -> res.get("summary").toString())
                .doOnError(err -> log.error("[AiEngineClient] 요약 실패: {}", err.getMessage()));
    }
}
