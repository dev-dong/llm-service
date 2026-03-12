package com.dongho.llmservice.controller;

import com.dongho.llmservice.service.ConversationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.Map;

@RestController
@RequestMapping("/api/internal")
@RequiredArgsConstructor
public class InternalController {

    private final ConversationService conversationService;

    @GetMapping("/snapshot/{sessionId}")
    public Mono<Map<String, String>> getSnapshot(@PathVariable String sessionId) {
        return conversationService.getSnapshot(sessionId)
                .map(code -> Map.of("code", code))
                .defaultIfEmpty(Map.of("code", ""));
    }
}
