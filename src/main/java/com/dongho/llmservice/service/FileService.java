package com.dongho.llmservice.service;

import com.dongho.llmservice.config.FileProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.nio.file.Files;
import java.nio.file.Path;

@Slf4j
@Service
@RequiredArgsConstructor
public class FileService {

    private final FileProperties fileProperties;

    public Mono<String> readFile(String filePath) {
        return Mono.fromCallable(() -> {
                    Path path = Path.of(filePath);

                    if (!Files.exists(path)) {
                        throw new IllegalArgumentException("File does not exist: " + filePath);
                    }

                    long fileSizeMb = Files.size(path) / (1024 * 1024);
                    if (fileSizeMb > fileProperties.getMaxSizeMb()) {
                        throw new IllegalArgumentException("File size exceeds maximum allowed: " + fileProperties.getMaxSizeMb() + "MB");
                    }

                    String fileName = path.getFileName().toString();
                    boolean allowed = fileProperties.getAllowedExtensions()
                            .stream()
                            .anyMatch(fileName::endsWith);
                    if (!allowed) {
                        throw new IllegalArgumentException("File extension not allowed: " + fileName);
                    }

                    return Files.readString(path);
                })
                .subscribeOn(Schedulers.boundedElastic())
                .doOnError(err -> log.error("Error reading file: {}", filePath, err));
    }
}
