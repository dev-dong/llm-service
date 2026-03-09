package com.dongho.llmservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;

@Getter
public class ChatRequest {

    @NotBlank
    @Size(max = 20000)
    private String query;
    private String sessionId;
    private String filePath;
}
