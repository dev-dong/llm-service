package com.dongho.llmservice.service;

import com.dongho.llmservice.model.MessageItem;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class ConversationServiceTest {

    @Autowired
    private ConversationService conversationService;

    @Test
    void add_message_test() {
        MessageItem message = MessageItem.builder()
                .role("assistant")
                .content("hello")
                .build();
        conversationService.addMessage("test", message).block();
    }
}