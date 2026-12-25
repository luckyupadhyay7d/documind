package com.springai.chat.controller;

import com.springai.chat.service.ChatService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ChatController.class)
class ChatControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ChatService chatService;

    @Test
    void shouldReturnAiResponse() throws Exception {

        String documentId = "7ff8e7d9-2e36-4a78-8290-7d4c7a278b80";

        when(chatService.getResponse(
                "Explain Spring Boot",
                "test-conversation-id",
                documentId
        )).thenReturn("Spring Boot is a Java framework.");

        mockMvc.perform(post("/api/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "message": "Explain Spring Boot",
                          "conversationId": "test-conversation-id",
                          "documentId": "%s"
                        }
                        """.formatted(documentId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer")
                        .value("Spring Boot is a Java framework."))
                .andExpect(jsonPath("$.conversationId")
                        .value("test-conversation-id"));

        verify(chatService).getResponse(
                "Explain Spring Boot",
                "test-conversation-id",
                documentId
        );
    }

    @Test
    void shouldReturnBadRequestForEmptyMessage() throws Exception {

        mockMvc.perform(post("/api/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "message": "",
                          "documentId": "7ff8e7d9-2e36-4a78-8290-7d4c7a278b80"
                        }
                        """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(chatService);
    }

    @Test
    void shouldReturnBadRequestForMissingDocumentId() throws Exception {

        mockMvc.perform(post("/api/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "message": "Explain Spring Boot"
                        }
                        """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(chatService);
    }

    @Test
    void shouldReturnBadRequestForInvalidJson() throws Exception {

        mockMvc.perform(post("/api/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"message":
                        """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(chatService);
    }
}