package com.springai.chat.service;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.ai.vectorstore.VectorStore;

import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class ChatServiceTest {

    @Test
    void shouldReturnAiResponseWhenRedisCacheHits() {

        // 1. Create mocks
        ChatClient chatClient = mock(ChatClient.class);

        ChatClient.ChatClientRequestSpec requestSpec =
                mock(ChatClient.ChatClientRequestSpec.class);

        ChatClient.CallResponseSpec responseSpec =
                mock(ChatClient.CallResponseSpec.class);

        StringRedisTemplate redisTemplate =
                mock(StringRedisTemplate.class);

        @SuppressWarnings("unchecked")
        ValueOperations<String, String> valueOperations =
                mock(ValueOperations.class);

        VectorStore vectorStore = mock(VectorStore.class);

        ChatResponse chatResponse = mock(ChatResponse.class);

        Generation generation = mock(Generation.class);

        AssistantMessage assistantMessage =
                mock(AssistantMessage.class);

        // 2. Mock Redis cache hit
        when(redisTemplate.opsForValue())
                .thenReturn(valueOperations);

        when(valueOperations.get(anyString()))
                .thenReturn("Spring Boot is a Java framework.");

        // 3. Mock ChatClient method chain
        when(chatClient.prompt())
                .thenReturn(requestSpec);

        when(requestSpec.system(anyString()))
                .thenReturn(requestSpec);

        when(requestSpec.user(anyString()))
                .thenReturn(requestSpec);

        when(requestSpec.advisors(any(Consumer.class)))
                .thenReturn(requestSpec);

        when(requestSpec.call())
                .thenReturn(responseSpec);

        // 4. Mock AI response
        when(responseSpec.chatResponse())
                .thenReturn(chatResponse);

        when(chatResponse.getResult())
                .thenReturn(generation);

        when(generation.getOutput())
                .thenReturn(assistantMessage);

        when(assistantMessage.getText())
                .thenReturn("Spring Boot is a Java framework.");

        // 5. Create ChatService
        ChatService chatService = new ChatService(
                chatClient,
                vectorStore,
                redisTemplate
        );

        // 6. Execute actual method
        String result = chatService.getResponse(
                "Explain Spring Boot",
                "test-conversation-id",
                "7ff8e7d9-2e36-4a78-8290-7d4c7a278b80"
        );

        // 7. Verify response
        assertEquals(
                "Spring Boot is a Java framework.",
                result
        );

        // 8. Verify Redis cache was checked
        verify(valueOperations).get(anyString());

        // 9. Verify VectorStore was not called
        verifyNoInteractions(vectorStore);

        // 10. Verify AI response generation
        verify(chatClient).prompt();
        verify(requestSpec).call();
    }
}