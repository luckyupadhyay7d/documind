//package com.springai.chat.controller;
//
//import com.springai.chat.dto.ChatRequest;
//import com.springai.chat.dto.ChatResponse;
//import com.springai.chat.service.ChatService;
//
//import jakarta.validation.Valid;
//
//import org.springframework.http.ResponseEntity;
//import org.springframework.web.bind.annotation.*;
//
//@RestController
//@RequestMapping("/api/chat")
//public class ChatController {
//
//    private final ChatService chatService;
//
//    public ChatController(ChatService chatService) {
//        this.chatService = chatService;
//    }
//
//    @PostMapping
//    public ResponseEntity<ChatResponse> chat(
//            @Valid @RequestBody ChatRequest request) {
//
//        String answer = chatService.getResponse(request.message());
//
//        return ResponseEntity.ok(new ChatResponse(answer));
//    }
//}


package com.springai.chat.controller;

import java.util.UUID;

import com.springai.chat.dto.ChatRequest;
import com.springai.chat.dto.ChatResponse;
import com.springai.chat.service.ChatService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping
    public ResponseEntity<ChatResponse> chat(
            @Valid @RequestBody ChatRequest request) {

        String conversationId = request.conversationId();

        if (conversationId == null || conversationId.isBlank()) {
            conversationId = UUID.randomUUID().toString();
        }

        String answer = chatService.getResponse(
                request.message(),
                conversationId,
                request.documentId()
        );

        return ResponseEntity.ok(
                new ChatResponse(conversationId, answer));
    }
}
