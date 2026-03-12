package com.dongho.llmservice.dto;

import com.dongho.llmservice.model.MessageItem;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class InvokeRequest {
    private String query;
    private String sessionId;
    private List<MessageItem> history;
    private String summary;
    private String codeSnapshot;
}
