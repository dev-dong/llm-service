package com.dongho.llmservice.service;

import com.dongho.llmservice.model.MessageItem;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ConversationService {

    private final ReactiveRedisTemplate<String, MessageItem> messageRedisTemplate;
    private final ReactiveRedisTemplate<String, String> snapshotRedisTemplate;

    @Value(value = "${conversation.ttl-hours}")
    private long ttlHours;

    @Value(value = "${conversation.max-history}")
    private int maxHistory;

    @Value(value = "${conversation.summary-threshold}")
    private int summaryThreshold;

    private String historyKey(String sessionId) {
        return "session:" + sessionId + ":history";
    }

    private String snapshotKey(String sessionId) {
        return "session:" + sessionId + ":snapshot";
    }

    private String summaryKey(String sessionId) {
        return "session:" + sessionId + ":summary";
    }

    // 히스토리 전체 조회
    public Mono<List<MessageItem>> getHistory(String sessionId) {
        return messageRedisTemplate.opsForList()
                .range(historyKey(sessionId), 0, -1)
                .collectList();
    }

    // 메시지 추가
    public Mono<Void> addMessage(String sessionId, MessageItem message) {
        String key = historyKey(sessionId);
        return messageRedisTemplate.opsForList()
                .rightPush(key, message)
                .then(messageRedisTemplate.expire(key, Duration.ofHours(ttlHours)))
                .then();
    }

    // 히스토리 요약 트리거 여부 판단
    public Mono<Boolean> needsSummary(String sessionId) {
        return messageRedisTemplate.opsForList()
                .size(historyKey(sessionId))
                .map(size -> size >= summaryThreshold);
    }

    // 히스토리 maxHistory개만 남기고 자르기
    public Mono<Void> trimHistory(String sessionId) {
        return messageRedisTemplate.opsForList()
                .trim(historyKey(sessionId), -maxHistory, -1)
                .then();
    }

    public Mono<String> getSnapshot(String sessionId) {
        return snapshotRedisTemplate.opsForValue()
                .get(snapshotKey(sessionId));
    }

    public Mono<Void> saveSnapshot(String sessionId, String code) {
        return snapshotRedisTemplate.opsForValue()
                .set(snapshotKey(sessionId), code, Duration.ofHours(ttlHours))
                .then();
    }

    public Mono<String> getSummary(String sessionId) {
        return snapshotRedisTemplate.opsForValue()
                .get(summaryKey(sessionId));
    }

    public Mono<Void> saveSummary(String sessionId, String summary) {
        return snapshotRedisTemplate.opsForValue()
                .set(summaryKey(sessionId), summary, Duration.ofHours(ttlHours))
                .then();
    }
}
