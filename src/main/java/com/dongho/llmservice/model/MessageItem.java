package com.dongho.llmservice.model;

import lombok.*;

@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
public class MessageItem {
    private String role; // user, assistant
    private String content;
}
