package com.dongho.llmservice.model;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class MessageItem {
    private String role; // user, assistant
    private String content;
}
