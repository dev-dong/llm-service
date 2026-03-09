package com.dongho.llmservice.config;

import com.dongho.llmservice.model.MessageItem;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.ReactiveRedisConnectionFactory;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

@Configuration
public class RedisConfig {

    // 대화 히스토리 저장용 (List<MessageItem>)
    @Bean
    public ReactiveRedisTemplate<String, MessageItem> messageRedisTemplate(
            ReactiveRedisConnectionFactory factory,
            ObjectMapper mapper
    ) {
        Jackson2JsonRedisSerializer<MessageItem> serializer = new Jackson2JsonRedisSerializer<>(mapper, MessageItem.class);

        RedisSerializationContext<String, MessageItem> context = RedisSerializationContext.<String, MessageItem>newSerializationContext()
                .key(new StringRedisSerializer())
                .value(serializer)
                .hashKey(new StringRedisSerializer())
                .hashValue(serializer)
                .build();

        return new ReactiveRedisTemplate<>(factory, context);
    }

    // 코드 스냅샷 저장용 (String)
    @Bean
    public ReactiveRedisTemplate<String, String> snapshotRedisTemplate(ReactiveRedisConnectionFactory factory) {
        RedisSerializationContext<String, String> context = RedisSerializationContext.<String, String>newSerializationContext()
                .key(new StringRedisSerializer())
                .value(new StringRedisSerializer())
                .hashKey(new StringRedisSerializer())
                .hashValue(new StringRedisSerializer())
                .build();

        return new ReactiveRedisTemplate<>(factory, context);
    }
}
