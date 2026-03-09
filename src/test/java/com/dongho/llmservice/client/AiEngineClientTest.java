package com.dongho.llmservice.client;

import com.dongho.llmservice.dto.InvokeRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class AiEngineClientTest {

    @Autowired
    private AiEngineClient aiEngineClient;

    @Test
    void streaming_test() {
        InvokeRequest request = InvokeRequest.builder()
                .query("안녕 내이름은 이동호야")
                .history(List.of())
                .summary("")
                .build();
        aiEngineClient.stream(request)
                .doOnNext(event -> System.out.println(event.data()))
                .blockLast();
    }
}