package com.dongho.llmservice.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.file")
public class FileProperties {
    private int maxSizeMb;
    private List<String> allowedExtensions;
}
